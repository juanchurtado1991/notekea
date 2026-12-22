package app.notekea.sync.data

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictChoice
import app.notekea.sync.domain.FakeGitRepository
import app.notekea.sync.domain.FakeSyncSettingsStore
import app.notekea.sync.domain.FakeTokenStore
import app.notekea.sync.domain.SyncError
import app.notekea.sync.domain.SyncSettings
import app.notekea.sync.domain.SyncStatus
import app.notekea.sync.domain.UnfinishedSync
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The bug hunt of 2026-11-17: connecting or settling a conflict on a vault cut short in a merge committed Git's
 * conflict marks, and a conflict that could not be settled was not said.
 */
class SyncEngineInterruptedTest {
    private val repository = FakeGitRepository()
    private val settings = FakeSyncSettingsStore()

    private fun TestScope.engine(): SyncEngine = SyncEngine(
        VAULT,
        repository,
        FakeTokenStore(),
        settings,
        { MutableSharedFlow() },
        backgroundScope
    )

    @Test
    fun `connecting a vault left in the middle of a merge commits nothing and says it waits for a repair`() = runTest {
        val engine = engine()
        repository.unfinished = UnfinishedSync(listOf(PLAN))

        val connected = engine.connect(SyncSettings(URL), null)

        assertEquals(
            listOf<Any?>(true, INTERRUPTED, emptyList<String>(), null),
            listOf(
                connected is Outcome.Failure,
                engine.status.value,
                repository.calls.toList(),
                settings.settings[VAULT]
            )
        )
    }

    // The code review of 2026-12-20: the reason was an English sentence written in the data layer, shown untranslated.
    @Test
    fun `connecting a vault left in the middle of a merge fails as interrupted, for Settings to say in its words`() =
        runTest {
            repository.unfinished = UnfinishedSync(listOf(PLAN))

            val connected = engine().connect(SyncSettings(URL), null)

            assertEquals(
                Outcome.Failure(SyncError.Interrupted),
                connected
            )
        }

    @Test
    fun `settling a conflict in a vault left in the middle of a merge waits for the repair`() = runTest {
        val engine = engine()

        engine.connect(SyncSettings(URL), null)

        repository.unfinished = UnfinishedSync(listOf(PLAN))
        repository.calls.clear()

        engine.resolve(PLAN, ConflictChoice.MINE)

        assertEquals(
            INTERRUPTED to emptyList<String>(),
            engine.status.value to repository.calls.toList()
        )
    }

    @Test
    fun `a conflict that could not be settled says why, and nothing is synced`() = runTest {
        val engine = engine()

        engine.connect(SyncSettings(URL), null)

        repository.resolveError = SyncError.Failed(LOCKED)
        repository.calls.clear()

        engine.resolve(PLAN, ConflictChoice.MINE)

        assertEquals(
            SyncStatus.Failed(message = LOCKED) to listOf("resolve Plan.md MINE"),
            engine.status.value to repository.calls.toList()
        )
    }

    private companion object {
        const val VAULT = "/vaults/Notes"
        const val URL = "https://example.com/notes.git"
        const val LOCKED = "The note is open in another program"
        val PLAN = RelativePath("Plan.md")
        val INTERRUPTED = SyncStatus.Interrupted(listOf(PLAN))
    }
}
