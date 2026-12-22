package app.notekea.sync.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictChoice
import app.notekea.sync.domain.RepairChoice
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.RepositoryState
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/**
 * The bug hunt of 2026-11-17, on real repositories: a rebase cut short listed the whole vault as changed here and
 * "take remote" lost the commits not replayed yet; connecting or settling a conflict mid-merge committed its marks.
 */
class JGitRebaseRepairTest : TwoComputers("notekea-rebase-repair") {
    private fun trashed(): Map<String, String> {
        val trash = File(desktop, ".trash/Sync repair")

        return trash
            .walkTopDown()
            .filter { it.isFile }
            .associate {
                it.relativeTo(trash).invariantSeparatorsPath to it.readText()
            }
    }

    /**
     * Both computers share Plan, Ideas and Shared; each changes Plan its own way and the laptop's reaches the remote.
     * The desktop also wrote Later in a commit of its own, then was left in the middle of rebasing both on the
     * laptop's side, stopped at Plan, with Later not replayed yet. Then the person writes on in Ideas.
     */
    private fun leftHalfWayInARebase() = runBlocking {
        listOf("Plan.md", "Ideas.md", "Shared.md").forEach {
            laptop.write(it, "# $it\n")
        }

        connect(laptop)
        connect(desktop)

        laptop.write("Plan.md", LAPTOP_PLAN)

        commit(laptop)

        git.push(laptop.path, null)

        desktop.write("Plan.md", DESKTOP_PLAN)

        commit(desktop)

        desktop.write("Later.md", LATER)

        commit(desktop)

        Git.open(desktop).use { opened ->
            opened.fetch().call()

            opened
                .rebase()
                .setUpstream(opened.repository.resolve("refs/remotes/origin/main"))
                .call()
        }

        desktop.write("Ideas.md", AFTER_CRASH)
    }

    private suspend fun connect(vault: File) {
        git.connect(vault.path, url, null)
    }

    private suspend fun commit(vault: File) {
        git.commitAll(vault.path, "work")
    }

    @Test
    fun `a rebase cut short lists the notes changed here, not the whole vault`() = runBlocking {
        leftHalfWayInARebase()

        assertEquals(
            true to listOf("Ideas.md", "Later.md", "Plan.md"),
            desktop.state().isRebasing to git
                .unfinished(desktop.path)
                ?.changedHere
                ?.map { it.value }
        )
    }

    @Test
    fun `going back to the remote from a rebase cut short keeps the commits not replayed in the trash`() = runBlocking {
        leftHalfWayInARebase()

        git.repair(desktop.path, RepairChoice.TAKE_REMOTE)

        val trash = trashed()

        assertEquals(
            listOf<Any?>(
                RepositoryState.SAFE,
                LAPTOP_PLAN,
                null,
                LATER,
                AFTER_CRASH,
                true,
                false
            ),
            listOf(
                desktop.state(),
                desktop.read("Plan.md"),
                desktop.read("Later.md"),
                trash["Later.md"],
                trash["Ideas.md"],
                DESKTOP_PLAN in trash.values,
                "Shared.md" in trash
            )
        )
    }

    @Test
    fun `connecting or settling a conflict in the middle of a rebase commits nothing`() = runBlocking {
        leftHalfWayInARebase()

        desktop.write("Plan (conflict).md", DESKTOP_PLAN)

        val head = Git.open(desktop).use { it.repository.resolve("HEAD") }

        val connected = git.connect(desktop.path, url, null)

        val resolved = git.resolve(
            desktop.path,
            RelativePath("Plan.md"),
            ConflictChoice.THEIRS
        )

        assertEquals(
            listOf<Any?>(true, true, head, true),
            listOf(
                connected is Outcome.Failure,
                resolved is Outcome.Failure,
                Git.open(desktop).use { it.repository.resolve("HEAD") },
                desktop.state().isRebasing
            )
        )
    }

    private companion object {
        const val LAPTOP_PLAN = "# Plan\n\nThe laptop's draft.\n"
        const val DESKTOP_PLAN = "# Plan\n\nThe desktop's draft.\n"
        const val LATER = "# Later\n\nWritten here after the draft, never pushed.\n"
        const val AFTER_CRASH = "# Ideas\n\nWritten after the crash.\n"
    }
}
