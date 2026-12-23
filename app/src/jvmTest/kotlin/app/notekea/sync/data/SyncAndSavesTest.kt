package app.notekea.sync.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictChoice
import app.notekea.sync.domain.RepairChoice
import app.notekea.sync.domain.SyncError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.RepositoryState
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/** A sync that comes in the middle of a save: it changes the vault's files once the save is done, never under it. */
@OptIn(ExperimentalCoroutinesApi::class)
class SyncAndSavesTest : TwoComputers("notekea-saves") {
    private val testDispatcher = StandardTestDispatcher()
    private val onTestTime = JGitRepository(FakeAppDispatchers(testDispatcher), Clock.System, locks)

    @Test
    fun `what the remote has is fetched during a save, and brought into the vault after it`() = runTest(testDispatcher) {
        laptop.write(PLAN, "first")
        listOf(laptop, desktop).forEach { git.connect(it.path, url, null) }
        laptop.write(PLAN, "laptop")
        git.commitAll(laptop.path, "work")
        git.push(laptop.path, null)

        val during = duringASave({ onTestTime.pull(desktop.path, null) }) {
            desktop.read(PLAN) to (desktop.theirs() == laptop.theirs())
        }

        assertEquals(("first" to true) to "laptop", during to desktop.read(PLAN))
    }

    @Test
    fun `a conflict is settled after a save`() = runTest(testDispatcher) {
        desktop.write(PLAN, "theirs")
        desktop.write("Plan (conflict).md", "mine")
        git.connect(desktop.path, url, null)

        val during = duringASave(
            { onTestTime.resolve(desktop.path, RelativePath(PLAN), ConflictChoice.MINE) }
        ) { desktop.read(PLAN) }

        assertEquals("theirs" to "mine", during to desktop.read(PLAN))
    }

    @Test
    fun `a vault left half way is repaired after a save`() = runTest(testDispatcher) {
        laptop.write(PLAN, "first")
        listOf(laptop, desktop).forEach { git.connect(it.path, url, null) }

        listOf(laptop, desktop).forEach {
            it.write(PLAN, it.name)
            git.commitAll(it.path, "work")
        }

        git.push(laptop.path, null)

        Git.open(desktop).use {
            it.fetch().call()
            it.merge().include(it.repository.resolve(THEIRS)).call()
        }

        val during = duringASave({ onTestTime.repair(desktop.path, RepairChoice.KEEP_MINE) }) { desktop.state() }

        assertEquals(RepositoryState.MERGING to RepositoryState.SAFE, during to desktop.state())
    }

    // What [seen] sees once [change] went as far as it can while a save is under way; then the change ends well.
    private suspend fun <T> TestScope.duringASave(
        change: suspend () -> Outcome<Unit, SyncError>,
        seen: () -> T
    ): T {
        val (changing, during) = locks.writing(RelativePath(PLAN)) {
            val changing = async { change() }
            advanceUntilIdle()
            changing to seen()
        }

        assertEquals(Outcome.Success(Unit), changing.await())
        return during
    }

    private fun File.theirs() = Git.open(this).use { it.repository.resolve(THEIRS) }

    private companion object {
        const val PLAN = "Plan.md"
        const val THEIRS = "refs/remotes/origin/main"
    }
}
