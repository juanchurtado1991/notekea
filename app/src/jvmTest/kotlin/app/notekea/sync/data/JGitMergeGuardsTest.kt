package app.notekea.sync.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.sync.domain.SyncError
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
 * The bug hunt of 2026-11-17, on real repositories: a merge that did not happen was a pull that worked, and a note
 * against a folder of its name was committed with one side only.
 */
class JGitMergeGuardsTest : TwoComputers("notekea-merge-guards") {
    private suspend fun bothConnected() {
        laptop.write("Plan.md", "# Plan\n")

        listOf(laptop, desktop).forEach {
            git.connect(it.path, url, null)
        }
    }

    private suspend fun commitAndPush(vault: File, path: String, text: String) {
        vault.write(path, text)
        git.commitAll(vault.path, "work")
        git.push(vault.path, null)
    }

    private fun messageOf(outcome: Outcome<*, SyncError>): String? =
        (outcome.errorOrNull() as? SyncError.Failed)?.message

    @Test
    fun `a merge stopped by a note written meanwhile is a failed pull that names it`() = runBlocking {
        bothConnected()

        commitAndPush(
            laptop,
            "Plan.md",
            "# Plan\n\nThe laptop's draft.\n"
        )

        desktop.write("Ideas.md", "# Ideas\n")

        git.commitAll(desktop.path, "work")

        // Written after the commit and before the pull, as a save that lands between the two.
        desktop.write("Plan.md", WRITTEN_MEANWHILE)

        val pulled = git.pull(desktop.path, null)

        assertEquals(
            listOf<Any?>(true, WRITTEN_MEANWHILE, RepositoryState.SAFE),
            listOf(
                messageOf(pulled)?.contains(other = "Plan.md"),
                desktop.read("Plan.md"),
                desktop.state()
            )
        )
    }

    @Test
    fun `a note here against a folder of its name on the remote fails the pull, the note kept`() = runBlocking {
        bothConnected()

        commitAndPush(laptop, "Projects/Idea.md", IDEA)

        desktop.write("Projects", NOTE)

        git.commitAll(desktop.path, "work")

        val pulled = git.pull(desktop.path, null)

        assertEquals(
            listOf<Any?>(true, NOTE, RepositoryState.SAFE),
            listOf(
                messageOf(pulled)?.contains(other = "Projects"),
                desktop.read("Projects"),
                desktop.state()
            )
        )
    }

    private companion object {
        const val WRITTEN_MEANWHILE = "# Plan\n\nWritten between the commit and the pull.\n"
        const val IDEA = "# Idea\n"
        const val NOTE = "A note named like the remote's folder.\n"
    }
}
