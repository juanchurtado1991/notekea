package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.FakeGitRepository
import app.notekea.feature.sync.domain.FakeSyncSettingsStore
import app.notekea.feature.sync.domain.FakeTokenStore
import app.notekea.feature.sync.domain.GoneChoice
import app.notekea.feature.sync.domain.RemoteAddress
import app.notekea.feature.sync.domain.RepairChoice
import app.notekea.feature.sync.domain.SyncError
import app.notekea.feature.sync.domain.SyncSettings
import app.notekea.feature.sync.domain.SyncStatus
import app.notekea.feature.sync.domain.UnfinishedSync
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SyncEngineTest {
    private val repository = FakeGitRepository()
    private val tokens = FakeTokenStore()
    private val settings = FakeSyncSettingsStore()
    private val edits = MutableSharedFlow<Unit>()

    private fun TestScope.engine(): SyncEngine = SyncEngine(
        VAULT,
        repository,
        tokens,
        settings,
        { edits },
        backgroundScope
    )

    private fun TestScope.settle() {
        advanceTimeBy(100.milliseconds)
        runCurrent()
    }

    @Test
    fun `a vault that does not sync stays quiet`() = runTest {
        val engine = engine()
        engine.start()
        settle()

        assertEquals(
            listOf<Any?>(SyncStatus.NotConfigured, emptyList<String>()),
            listOf(engine.status.value, repository.calls)
        )
    }

    @Test
    fun `connecting keeps the token in the keychain, and an edit is committed, pulled and pushed after 10 s`() =
        runTest {
            val engine = engine()
            engine.start()

            engine.connect(RemoteAddress(URL, TOKEN))

            settle()
            repository.calls.clear()

            edits.emit(Unit)
            advanceTimeBy(9.seconds)
            runCurrent()
            val early = repository.calls.toList()
            advanceTimeBy(2.seconds)
            runCurrent()
            settle()

            assertEquals(
                listOf<Any?>(
                    TOKEN,
                    emptyList<String>(),
                    listOf("commit", "pull $TOKEN", "push"),
                    UP_TO_DATE
                ),
                listOf(tokens.tokens[URL], early, repository.calls, engine.status.value)
            )
        }

    @Test
    fun `a vault closed while it connects, or changed once closed, is not watched nor synced`() = runTest {
        val engine = engine()
        engine.start()
        settle()

        val connecting = backgroundScope.launch { engine.connect(RemoteAddress(URL, TOKEN)) }
        runCurrent()
        engine.stop()
        connecting.join()
        engine.change(SyncSettings(URL, intervalMinutes = 1))
        repository.calls.clear()
        advanceTimeBy(5.minutes)
        settle()

        assertEquals(
            listOf<Any?>(SyncSettings(URL, intervalMinutes = 1), 0, emptyList<String>()),
            listOf(settings.settings[VAULT], edits.subscriptionCount.value, repository.calls)
        )
    }

    @Test
    fun `an open vault disconnected and connected again syncs again`() = runTest {
        val engine = engine()
        engine.start()
        engine.connect(RemoteAddress(URL, TOKEN))
        settle()
        engine.disconnect()
        settle()
        val disconnected = edits.subscriptionCount.value

        engine.connect(RemoteAddress(URL, TOKEN))
        settle()

        assertEquals(0 to 1, disconnected to edits.subscriptionCount.value)
    }

    @Test
    fun `with auto-sync off an edit is only counted, and Sync now sends it`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL, false)

        val engine = engine()
        engine.start()
        settle()
        repository.calls.clear()
        repository.pending = 2

        edits.emit(Unit)
        advanceTimeBy(11.seconds)
        settle()
        val counted = engine.status.value to repository.calls.toList()

        engine.syncNow()

        assertEquals(
            (SyncStatus.Pending(changes = 2) to emptyList<String>()) to UP_TO_DATE,
            counted to engine.status.value
        )
    }

    @Test
    fun `with auto-sync off, opening the vault or changing its settings only reads where it stands`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL, false)
        repository.pending = 2
        val engine = engine()

        engine.start()
        settle()
        val opened = engine.status.value
        engine.change(SyncSettings(URL, false, intervalMinutes = 1))
        advanceTimeBy(3.minutes)
        settle()

        assertEquals(
            listOf<Any?>(SyncStatus.Pending(changes = 2), SyncStatus.Pending(changes = 2), emptyList<String>()),
            listOf(opened, engine.status.value, repository.calls)
        )
    }

    @Test
    fun `a vault that could not be read for an instant is looked at again, with no alarm`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL, false)
        repository.pending = 2
        repository.pendingErrors += SyncError.Busy
        val told = mutableListOf<SyncStatus>()
        val engine = engine()
        backgroundScope.launch { engine.status.collect { told += it } }

        engine.start()
        advanceTimeBy(11.seconds)
        settle()

        assertEquals(listOf(SyncStatus.NotConfigured, SyncStatus.Syncing, SyncStatus.Pending(changes = 2)), told)
    }

    @Test
    fun `a vault that cannot be read is said to be unknown, and known again once it can be read`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL, false, intervalMinutes = 1)
        repository.pending = 2
        repository.pendingErrors += List(2) { SyncError.Failed(LOCKED) }
        val engine = engine()

        engine.start()
        advanceTimeBy(11.seconds)
        settle()
        val unread = engine.status.value
        advanceTimeBy(1.minutes)
        settle()

        assertEquals(
            listOf(SyncStatus.Unknown(SyncError.Failed(LOCKED)), SyncStatus.Pending(changes = 2)),
            listOf(unread, engine.status.value)
        )
    }

    @Test
    fun `a sync that ended well does not say up to date when the vault cannot be read after it`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL)
        repository.pendingErrors += List(2) { SyncError.Busy }
        val engine = engine()

        engine.syncNow()
        val inDoubt = engine.status.value
        advanceTimeBy(11.seconds)
        settle()

        assertEquals(
            listOf(SyncStatus.Syncing, SyncStatus.Unknown(SyncError.Busy)),
            listOf(inDoubt, engine.status.value)
        )
    }

    @Test
    fun `Sync now starts at once while the vault waits to be looked at again, and that look is not made`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL, false)
        repository.pendingErrors += SyncError.Busy
        val engine = engine()
        engine.start()
        settle()

        backgroundScope.launch { engine.syncNow() }
        settle()
        val synced = repository.calls.toList() to engine.status.value
        repository.pendingErrors += SyncError.Busy
        advanceTimeBy(11.seconds)
        settle()

        assertEquals(
            listOf<Any>(listOf("commit", "pull null", "push") to UP_TO_DATE, UP_TO_DATE, 1),
            listOf(synced, engine.status.value, repository.pendingErrors.size)
        )
    }

    @Test
    fun `an edit in a vault already said to be unread does not hold Sync now`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL, false)
        repeat(3) { repository.pendingErrors += SyncError.Busy }
        val engine = engine()
        engine.start()
        advanceTimeBy(11.seconds)
        settle()
        val told = engine.status.value
        edits.emit(Unit)
        advanceTimeBy(11.seconds)
        settle()

        backgroundScope.launch { engine.syncNow() }
        settle()

        assertEquals(
            listOf<Any>(SyncStatus.Unknown(SyncError.Busy), listOf("commit", "pull null", "push"), UP_TO_DATE),
            listOf(told, repository.calls, engine.status.value)
        )
    }

    @Test
    fun `an edit is committed on time while the vault waits to be looked at again`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL)
        val engine = engine()
        engine.start()
        settle()

        edits.emit(Unit)
        advanceTimeBy(5.seconds)
        repository.pendingErrors += SyncError.Busy
        backgroundScope.launch { engine.syncNow() }
        settle()
        repository.calls.clear()
        advanceTimeBy(5.seconds)
        settle()

        assertEquals(listOf("commit", "pull null", "push"), repository.calls)
    }

    @Test
    fun `a sync that breaks while the vault waits to be looked at again does not leave it in doubt`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL, false)
        repository.pendingErrors += SyncError.Busy
        repository.pending = 2
        val engine = engine()
        engine.start()
        settle()

        val stopped = launch { engine.connect(RemoteAddress(URL, TOKEN)) }
        runCurrent()
        stopped.cancelAndJoin()
        advanceTimeBy(11.seconds)
        settle()

        assertEquals(SyncStatus.Pending(changes = 2), engine.status.value)
    }

    @Test
    fun `with auto-sync off, a folder that could not be read is said until it can be`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL, false, intervalMinutes = 1)
        val folder = SyncError.FolderUnreadable(RelativePath("Trips"))
        val engine = engine()
        engine.start()
        settle()
        repository.commitError = folder
        engine.syncNow()
        repository.pending = 2
        repository.pendingErrors += folder

        advanceTimeBy(1.minutes)
        settle()
        val stillUnread = engine.status.value
        advanceTimeBy(1.minutes)
        settle()

        assertEquals(
            listOf(SyncStatus.FolderUnreadable(folder.folder), SyncStatus.Pending(changes = 2)),
            listOf(stillUnread, engine.status.value)
        )
    }

    @Test
    fun `with auto-sync off, settling a conflict or repairing the vault sends nothing`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL, false)
        repository.pending = 1
        val engine = engine()

        engine.resolve(PLAN, ConflictChoice.BOTH)
        val resolved = engine.status.value
        repository.unfinished = UnfinishedSync(listOf(PLAN))
        engine.repair(RepairChoice.KEEP_MINE)

        assertEquals(
            listOf<Any?>(
                SyncStatus.Pending(changes = 1),
                SyncStatus.Pending(changes = 1),
                listOf("resolve ${PLAN.value} BOTH", "repair KEEP_MINE")
            ),
            listOf(resolved, engine.status.value, repository.calls)
        )
    }

    @Test
    fun `offline is shown and tried again on the next interval, a refused token is shown`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL, intervalMinutes = 1)

        repository.pullError = SyncError.Offline
        val engine = engine()
        engine.start()
        settle()
        val offline = engine.status.value

        repository.pullError = null
        advanceTimeBy(1.minutes)
        settle()
        val back = engine.status.value

        repository.pullError = SyncError.AuthFailed
        engine.syncNow()

        assertEquals(
            listOf(SyncStatus.Offline, UP_TO_DATE, SyncStatus.AuthFailed),
            listOf(offline, back, engine.status.value)
        )
    }

    @Test
    fun `a conflict stays in the status until it is settled`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL)
        repository.conflictsAfterPull = listOf(PLAN)
        val engine = engine()
        engine.start()
        settle()
        val conflict = engine.status.value

        engine.resolve(PLAN, ConflictChoice.BOTH)

        assertEquals(
            listOf<Any?>(SyncStatus.Conflict(listOf(PLAN)), UP_TO_DATE, true),
            listOf(
                conflict,
                engine.status.value,
                "resolve ${PLAN.value} BOTH" in repository.calls
            )
        )
    }

    @Test
    fun `a push refused because the remote moved is pulled and pushed again`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL)
        repository.pushErrors += SyncError.Failed("rejected")
        val engine = engine()
        engine.syncNow()

        assertEquals(
            listOf<Any?>(listOf("commit", "pull null", "push", "pull null", "push"), UP_TO_DATE),
            listOf(repository.calls, engine.status.value)
        )
    }

    @Test
    fun `a push turned down is tried once more, as two at once are, then said`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL)
        repository.pushErrors += SyncError.Refused("failed to update ref")
        val engine = engine()
        engine.syncNow()
        val afterOne = engine.status.value

        repository.pushErrors += List(2) { SyncError.Refused("rule violations") }
        engine.syncNow()

        assertEquals(
            listOf(UP_TO_DATE, SyncStatus.Failed(SyncError.Refused("rule violations"))),
            listOf(afterOne, engine.status.value)
        )
    }

    @Test
    fun `a token the remote refuses is not kept, one that only met no connection is`() = runTest {
        val engine = engine()
        repository.connectError = SyncError.AuthFailed

        engine.connect(RemoteAddress(URL, TOKEN))

        val refused = tokens.tokens[URL]
        repository.connectError = SyncError.Offline

        engine.connect(RemoteAddress(URL, TOKEN))

        assertEquals(null to TOKEN, refused to tokens.tokens[URL])
    }

    @Test
    fun `a token typed that did not connect, whatever stopped it, leaves the good one saved before it`() = runTest {
        val engine = engine()
        engine.connect(RemoteAddress(URL, TOKEN))

        val kept = listOf(SyncError.AuthFailed, SyncError.Offline, SyncError.Failed("rejected")).map {
            repository.connectError = it
            engine.connect(RemoteAddress(URL, "mistyped"))
            tokens.tokens[URL]
        }

        repository.connectError = null
        val stopped = launch { engine.connect(RemoteAddress(URL, "mistyped")) }
        runCurrent()
        stopped.cancelAndJoin()

        assertEquals(List(4) { TOKEN }, kept + tokens.tokens[URL])
    }

    @Test
    fun `settings that cannot be written leave the vault not connected, with the token it had`() = runTest {
        val engine = engine()
        engine.connect(RemoteAddress(URL, TOKEN))
        settings.isFull = true

        val connected = engine.connect(RemoteAddress(URL, "other"), intervalMinutes = 1)

        assertEquals(
            listOf<Any?>(true, SyncSettings(URL), TOKEN),
            listOf(connected is Outcome.Failure, settings.settings[VAULT], tokens.tokens[URL])
        )
    }

    @Test
    fun `a connection cut short is taken back when the vault opens, unless its settings were written`() = runTest {
        repository.tried = URL
        val engine = engine()
        engine.start()
        settle()

        settings.settings[VAULT] = SyncSettings(URL, false)
        repository.tried = URL
        engine.start()
        settle()

        assertEquals(listOf("take back $URL", "keep $URL"), repository.calls)
    }

    @Test
    fun `a vault left in the middle of a merge syncs nothing until it is repaired, then syncs`() = runTest {
        val engine = engine()

        engine.connect(RemoteAddress(URL, TOKEN))

        repository.calls.clear()
        repository.unfinished = UnfinishedSync(listOf(PLAN))
        engine.syncNow()
        val interrupted = engine.status.value to repository.calls.toList()

        engine.repair(RepairChoice.KEEP_MINE)

        assertEquals(
            listOf<Any?>(
                SyncStatus.Interrupted(changedHere = listOf(PLAN)) to emptyList<String>(),
                "repair KEEP_MINE",
                UP_TO_DATE
            ),
            listOf<Any?>(interrupted, repository.calls.first(), engine.status.value)
        )
    }

    @Test
    fun `a repair that fails says why, and nothing is synced`() = runTest {
        val engine = engine()

        engine.connect(RemoteAddress(URL, TOKEN))

        repository.unfinished = UnfinishedSync(listOf(PLAN))
        repository.repairError = SyncError.Failed(LOCKED)
        repository.calls.clear()

        engine.repair(RepairChoice.KEEP_MINE)

        assertEquals(
            SyncStatus.Failed(SyncError.Failed(LOCKED)) to listOf("repair KEEP_MINE"),
            engine.status.value to repository.calls.toList()
        )
    }

    @Test
    fun `disconnecting forgets the settings and the token`() = runTest {
        val engine = engine()

        engine.connect(RemoteAddress(URL, TOKEN))

        engine.disconnect()

        assertEquals(
            listOf<Any?>(null, null, SyncStatus.NotConfigured),
            listOf(settings.settings[VAULT], tokens.tokens[URL], engine.status.value)
        )
    }

    @Test
    fun `disconnecting while a sync runs and another waits leaves the vault not configured`() = runTest {
        val engine = engine()
        engine.connect(RemoteAddress(URL, TOKEN))
        settle()
        repository.calls.clear()

        backgroundScope.launch { engine.syncNow() }
        runCurrent()
        backgroundScope.launch { engine.disconnect() }
        runCurrent()
        backgroundScope.launch { engine.syncNow() }
        settle()

        assertEquals(
            listOf<Any?>(SyncStatus.NotConfigured, listOf("commit", "pull $TOKEN", "push"), null),
            listOf(engine.status.value, repository.calls, tokens.tokens[URL])
        )
    }

    @Test
    fun `a sync asked for by hand ends even when the screen that asked is closed`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL, isAuto = false)
        repository.commitError = SyncError.NotesGone(listOf(PLAN, FILM))
        val engine = engine()
        val asking = backgroundScope.launch { engine.syncNow() }
        runCurrent()

        asking.cancel()
        settle()

        assertEquals(SyncStatus.NotesGone(listOf(PLAN, FILM)), engine.status.value)
    }

    @Test
    fun `a vault disconnected during a sync is, even when the screen that asked is closed`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL, isAuto = false)
        val engine = engine()
        backgroundScope.launch { engine.syncNow() }
        runCurrent()
        val asking = backgroundScope.launch { engine.disconnect() }
        runCurrent()

        asking.cancel()
        settle()

        assertEquals(null to SyncStatus.NotConfigured, settings.settings[VAULT] to engine.status.value)
    }

    @Test
    fun `the files a commit left out are kept until the person read them`() = runTest {
        settings.settings[VAULT] = SyncSettings(URL)
        val engine = engine()
        repository.waiting = listOf(FILM)
        engine.syncNow()
        engine.syncNow()
        val told = engine.leftOut.value

        engine.acknowledgeLeftOut()
        engine.syncNow()

        assertEquals(
            listOf(listOf(FILM), emptyList(), emptyList()),
            listOf(told, engine.leftOut.value, repository.waiting)
        )
    }

    @Test
    fun `the files kept on this computer are told until the person read them, and those not read stay named`() =
        runTest {
            settings.settings[VAULT] = SyncSettings(URL)
            val engine = engine()
            repository.keptHere = listOf(PLAN)
            repository.unread = listOf(FILM)

            engine.syncNow()
            val told = engine.keptHere.value to engine.status.value
            engine.acknowledgeKeptHere(isShared = true)
            repository.unread = emptyList()
            engine.syncNow()

            assertEquals(
                listOf<Any>(
                    listOf(PLAN) to SyncStatus.FilesUnread(listOf(FILM)),
                    emptyList<RelativePath>() to UP_TO_DATE,
                    listOf(PLAN)
                ),
                listOf(told, engine.keptHere.value to engine.status.value, repository.shared)
            )
        }

    @Test
    fun `the files connecting left out are told too`() = runTest {
        val engine = engine()
        repository.waiting = listOf(FILM)
        engine.connect(RemoteAddress(URL, TOKEN))
        assertEquals(listOf(FILM), engine.leftOut.value)
    }

    @Test
    fun `a token the keychain refuses leaves the status as it was`() = runTest {
        val engine = engine()
        tokens.isLocked = true

        val thrown = runCatching {
            engine.connect(RemoteAddress(URL, TOKEN))
        }

        assertEquals(
            listOf<Any?>(true, SyncStatus.NotConfigured, emptyList<String>()),
            listOf(thrown.isFailure, engine.status.value, repository.calls.toList())
        )
    }

    @Test
    fun `a token the keychain did not keep is told until it is read`() = runTest {
        val engine = engine()
        tokens.isRefusing = true
        engine.connect(RemoteAddress(URL, TOKEN))
        val told = engine.isTokenUnkept.value

        engine.acknowledgeToken()

        assertEquals(true to false, told to engine.isTokenUnkept.value)
    }

    @Test
    fun `a vault that stops syncing says nothing more of its token, and its repository is left`() = runTest {
        val engine = engine()
        tokens.isRefusing = true
        engine.connect(RemoteAddress(URL, TOKEN))
        val told = engine.isTokenUnkept.value

        engine.disconnect()

        assertEquals(listOf(true, false, listOf(VAULT)), listOf(told, engine.isTokenUnkept.value, repository.left))
    }

    @Test
    fun `files gone are not settled in a vault left in the middle of a merge`() = runTest {
        val engine = engine()
        settings.settings[VAULT] = SyncSettings(URL)
        repository.unfinished = UnfinishedSync(listOf(PLAN))

        engine.settleGone(listOf(PLAN, FILM), GoneChoice.DELETE)

        assertEquals(
            SyncStatus.Interrupted(listOf(PLAN)) to emptyList(),
            engine.status.value to repository.calls.toList()
        )
    }

    @Test
    fun `files gone without the app stop the sync until the person answers, and then it goes on`() = runTest {
        val engine = engine()
        settings.settings[VAULT] = SyncSettings(URL, isAuto = false)
        repository.commitError = SyncError.NotesGone(listOf(PLAN, FILM))
        engine.syncNow()
        val asked = engine.status.value
        val before = repository.calls.toList()

        engine.settleGone(listOf(PLAN, FILM), GoneChoice.BRING_BACK)

        assertEquals(
            listOf<Any?>(
                SyncStatus.NotesGone(listOf(PLAN, FILM)),
                listOf("commit"),
                listOf("settle gone Plan.md, Film.mp4 BRING_BACK", "commit", "pull null", "push"),
                UP_TO_DATE
            ),
            listOf(asked, before, repository.calls.drop(before.size), engine.status.value)
        )
    }

    @Test
    fun `a folder that cannot be read stops the sync, and it is named`() = runTest {
        val engine = engine()
        settings.settings[VAULT] = SyncSettings(URL)
        repository.commitError = SyncError.FolderUnreadable(RelativePath("Trips"))

        engine.syncNow()

        assertEquals(
            SyncStatus.FolderUnreadable(RelativePath("Trips")) to listOf("commit"),
            engine.status.value to repository.calls.toList()
        )
    }

    private companion object {
        const val VAULT = "/vaults/Notes"
        const val URL = "https://example.com/notes.git"
        const val TOKEN = "secret"
        const val LOCKED = "The index is locked"
        val PLAN = RelativePath("Plan.md")
        val FILM = RelativePath("Film.mp4")
        val UP_TO_DATE = SyncStatus.UpToDate
    }
}
