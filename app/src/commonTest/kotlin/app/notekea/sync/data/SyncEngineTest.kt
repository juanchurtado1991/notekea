package app.notekea.sync.data

import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictChoice
import app.notekea.sync.domain.FakeGitRepository
import app.notekea.sync.domain.FakeSyncSettingsStore
import app.notekea.sync.domain.FakeTokenStore
import app.notekea.sync.domain.RepairChoice
import app.notekea.sync.domain.SyncError
import app.notekea.sync.domain.SyncSettings
import app.notekea.sync.domain.SyncStatus
import app.notekea.sync.domain.UnfinishedSync
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** A vault's sync over a fake repository: when it commits, pulls and pushes, and what the status bar is told. */
@OptIn(ExperimentalCoroutinesApi::class)
class SyncEngineTest {
    private val repository = FakeGitRepository()
    private val tokens = FakeTokenStore()
    private val settings = FakeSyncSettingsStore()
    private val edits = MutableSharedFlow<Unit>()

    private fun TestScope.engine(): SyncEngine = SyncEngine(
        vaultPath = VAULT,
        repository = repository,
        tokens = tokens,
        settingsStore = settings,
        edits = { edits },
        scope = backgroundScope
    )

    private fun TestScope.settle() {
        advanceTimeBy(delayTime = 100.milliseconds)
        runCurrent()
    }

    @Test
    fun `a vault that does not sync stays quiet`() = runTest {
        val engine = engine()
        engine.start()
        settle()

        assertEquals(
            expected = listOf<Any?>(SyncStatus.NotConfigured, emptyList<String>()),
            actual = listOf(engine.status.value, repository.calls)
        )
    }

    @Test
    fun `connecting keeps the token in the keychain, and an edit is committed, pulled and pushed after 10 s`() =
        runTest {
            val engine = engine()

            engine.connect(settings = SyncSettings(remoteUrl = URL), token = TOKEN)

            settle()
            repository.calls.clear()

            edits.emit(value = Unit)
            advanceTimeBy(delayTime = 9.seconds)
            runCurrent()
            val early = repository.calls.toList()
            advanceTimeBy(delayTime = 2.seconds)
            runCurrent()
            settle()

            assertEquals(
                expected = listOf<Any?>(TOKEN, emptyList<String>(), listOf("commit", "pull $TOKEN", "push"), UP_TO_DATE),
                actual = listOf(tokens.tokens[URL], early, repository.calls, engine.status.value)
            )
        }

    @Test
    fun `with auto-sync off an edit is only counted, and Sync now sends it`() = runTest {
        settings.settings[VAULT] = SyncSettings(remoteUrl = URL, isAuto = false)

        val engine = engine()
        engine.start()
        settle()
        repository.calls.clear()
        repository.pending = 2

        edits.emit(value = Unit)
        advanceTimeBy(delayTime = 11.seconds)
        settle()
        val counted = engine.status.value to repository.calls.toList()

        engine.syncNow()

        assertEquals(
            expected = (SyncStatus.Pending(changes = 2) to emptyList<String>()) to UP_TO_DATE,
            actual = counted to engine.status.value
        )
    }

    @Test
    fun `offline is shown and tried again on the next interval, a refused token is shown`() =
        runTest {
            settings.settings[VAULT] = SyncSettings(remoteUrl = URL, intervalMinutes = 1)

            repository.pullError = SyncError.Offline
            val engine = engine()
            engine.start()
            settle()
            val offline = engine.status.value

            repository.pullError = null
            advanceTimeBy(delayTime = 1.minutes)
            settle()
            val back = engine.status.value

            repository.pullError = SyncError.AuthFailed
            engine.syncNow()

            assertEquals(
                expected = listOf(SyncStatus.Offline, UP_TO_DATE, SyncStatus.AuthFailed),
                actual = listOf(offline, back, engine.status.value)
            )
        }

    @Test
    fun `a conflict stays in the status until it is settled`() = runTest {
        settings.settings[VAULT] = SyncSettings(remoteUrl = URL)
        repository.conflictsAfterPull = listOf(PLAN)
        val engine = engine()
        engine.start()
        settle()
        val conflict = engine.status.value

        engine.resolve(note = PLAN, choice = ConflictChoice.BOTH)

        assertEquals(
            expected = listOf<Any?>(SyncStatus.Conflict(notes = listOf(PLAN)), UP_TO_DATE, true),
            actual = listOf(
                conflict,
                engine.status.value,
                "resolve ${PLAN.value} BOTH" in repository.calls
            )
        )
    }

    @Test
    fun `a push refused because the remote moved is pulled and pushed again`() = runTest {
        settings.settings[VAULT] = SyncSettings(remoteUrl = URL)
        repository.pushErrors += SyncError.Failed(message = "rejected")
        val engine = engine()
        engine.syncNow()

        assertEquals(
            expected = listOf<Any?>(
                listOf("commit", "pull null", "push", "pull null", "push"),
                UP_TO_DATE
            ),
            actual = listOf(repository.calls, engine.status.value)
        )
    }

    // Code review, 2026-11-14: a refused token stayed in the keychain and was sent again with the field empty.
    @Test
    fun `a token the remote refuses is not kept, one that only met no connection is`() = runTest {
        val engine = engine()
        repository.connectError = SyncError.AuthFailed

        engine.connect(settings = SyncSettings(remoteUrl = URL), token = TOKEN)

        val refused = tokens.tokens[URL]
        repository.connectError = SyncError.Offline

        engine.connect(settings = SyncSettings(remoteUrl = URL), token = TOKEN)

        assertEquals(
            expected = null to TOKEN,
            actual = refused to tokens.tokens[URL]
        )
    }

    // Left open on 2026-11-13, done on 2026-11-14: a vault left in the middle of a merge by a crash.
    @Test
    fun `a vault left in the middle of a merge syncs nothing until it is repaired, then syncs`() =
        runTest {
            val engine = engine()

            engine.connect(settings = SyncSettings(remoteUrl = URL), token = TOKEN)

            repository.calls.clear()
            repository.unfinished = UnfinishedSync(changedHere = listOf(PLAN))
            engine.syncNow()
            val interrupted = engine.status.value to repository.calls.toList()

            engine.repair(choice = RepairChoice.KEEP_MINE)

            assertEquals(
                expected = listOf<Any?>(
                    SyncStatus.Interrupted(changedHere = listOf(PLAN)) to emptyList<String>(),
                    "repair KEEP_MINE",
                    UP_TO_DATE
                ),
                actual = listOf<Any?>(interrupted, repository.calls.first(), engine.status.value)
            )
        }

    // Code review, 2026-11-15: a failed repair was dropped, and the vault showed as interrupted again with no reason.
    @Test
    fun `a repair that fails says why, and nothing is synced`() = runTest {
        val engine = engine()

        engine.connect(settings = SyncSettings(remoteUrl = URL), token = TOKEN)

        repository.unfinished = UnfinishedSync(changedHere = listOf(PLAN))
        repository.repairError = SyncError.Failed(message = LOCKED)
        repository.calls.clear()

        engine.repair(choice = RepairChoice.KEEP_MINE)

        assertEquals(
            expected = SyncStatus.Failed(message = LOCKED) to listOf("repair KEEP_MINE"),
            actual = engine.status.value to repository.calls.toList()
        )
    }

    @Test
    fun `disconnecting forgets the settings and the token`() = runTest {
        val engine = engine()

        engine.connect(settings = SyncSettings(remoteUrl = URL), token = TOKEN)

        engine.disconnect()

        assertEquals(
            expected = listOf<Any?>(null, null, SyncStatus.NotConfigured),
            actual = listOf(settings.settings[VAULT], tokens.tokens[URL], engine.status.value)
        )
    }

    // The code review of 2026-11-22: a file that grew past 100 MB left the repository without a word.
    @Test
    fun `the files a commit left out are kept until the person read them`() = runTest {
        settings.settings[VAULT] = SyncSettings(remoteUrl = URL)
        val engine = engine()
        repository.waiting = listOf(FILM)
        engine.syncNow()
        engine.syncNow()
        val told = engine.leftOut.value

        engine.acknowledgeLeftOut()
        engine.syncNow()

        assertEquals(
            expected = listOf(listOf(FILM), emptyList(), emptyList()),
            actual = listOf(told, engine.leftOut.value, repository.waiting)
        )
    }

    // The review of that fix, 2026-11-23: connecting commits the whole vault, and what it left out was told nowhere.
    @Test
    fun `the files connecting left out are told too`() = runTest {
        val engine = engine()
        repository.waiting = listOf(FILM)
        engine.connect(settings = SyncSettings(remoteUrl = URL), token = TOKEN)
        assertEquals(expected = listOf(FILM), actual = engine.leftOut.value)
    }

    // The review of 2026-12-20: a keychain that refused the token left the status bar turning, "Syncing", for good.
    @Test
    fun `a token the keychain refuses leaves the status as it was`() = runTest {
        val engine = engine()
        tokens.isLocked = true

        val thrown = runCatching {
            engine.connect(settings = SyncSettings(remoteUrl = URL), token = TOKEN)
        }

        assertEquals(
            expected = listOf<Any?>(true, SyncStatus.NotConfigured, emptyList<String>()),
            actual = listOf(thrown.isFailure, engine.status.value, repository.calls.toList())
        )
    }

    private companion object {
        const val VAULT = "/vaults/Notes"
        const val URL = "https://example.com/notes.git"
        const val TOKEN = "secret"
        const val LOCKED = "The index is locked"
        val PLAN = RelativePath(value = "Plan.md")
        val FILM = RelativePath(value = "Film.mp4")
        val UP_TO_DATE = SyncStatus.UpToDate
    }
}
