package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictChoice
import app.notekea.feature.sync.domain.FakeGitRepository
import app.notekea.feature.sync.domain.FakeSyncSettingsStore
import app.notekea.feature.sync.domain.FakeTokenStore
import app.notekea.feature.sync.domain.RemoteAddress
import app.notekea.feature.sync.domain.SyncError
import app.notekea.feature.sync.domain.SyncStatus
import app.notekea.feature.sync.domain.UnfinishedSync
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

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

        val connected = engine.connect(RemoteAddress(URL, null))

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

    @Test
    fun `connecting a vault left in the middle of a merge fails as interrupted, for Settings to say in its words`() =
        runTest {
            repository.unfinished = UnfinishedSync(listOf(PLAN))

            val connected = engine().connect(RemoteAddress(URL, null))

            assertEquals(Outcome.Failure(SyncError.Interrupted), connected)
        }

    @Test
    fun `settling a conflict in a vault left in the middle of a merge waits for the repair`() = runTest {
        val engine = engine()

        engine.connect(RemoteAddress(URL, null))

        repository.unfinished = UnfinishedSync(listOf(PLAN))
        repository.calls.clear()

        engine.resolve(PLAN, ConflictChoice.MINE)

        assertEquals(INTERRUPTED to emptyList<String>(), engine.status.value to repository.calls.toList())
    }

    @Test
    fun `a conflict that could not be settled says why, and nothing is synced`() = runTest {
        val engine = engine()

        engine.connect(RemoteAddress(URL, null))

        repository.resolveError = SyncError.Failed(LOCKED)
        repository.calls.clear()

        engine.resolve(PLAN, ConflictChoice.MINE)

        assertEquals(
            SyncStatus.Failed(SyncError.Failed(LOCKED)) to listOf("resolve Plan.md MINE"),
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
