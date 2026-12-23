package app.notekea.sync.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictCopies
import app.notekea.sync.domain.SyncError
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.RepositoryState
import org.eclipse.jgit.storage.file.WindowCacheConfig
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/**
 * On real repositories: a merge that did not happen must not pass for a pull that worked, nor a note against a folder
 * of its name be committed with one side only.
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
    fun `a note written between the commit and the pull is kept beside the remote's`() = runBlocking {
        bothConnected()

        commitAndPush(laptop, "Plan.md", DRAFT)

        desktop.write("Ideas.md", "# Ideas\n")

        git.commitAll(desktop.path, "work")

        // Written after the commit and before the pull, as a save that lands between the two.
        desktop.write("Plan.md", WRITTEN_MEANWHILE)

        val pulled = git.pull(desktop.path, null)

        val copy = ConflictCopies.copyOf(RelativePath("Plan.md")).value

        assertEquals(
            listOf<Any?>(Outcome.Success(Unit), DRAFT, WRITTEN_MEANWHILE, RepositoryState.SAFE),
            listOf(pulled, desktop.read("Plan.md"), desktop.read(copy), desktop.state())
        )
    }

    @Test
    fun `a note here against a folder of its name on the remote fails the pull, every note kept`() = runBlocking {
        bothConnected()

        commitAndPush(laptop, "Projects/Idea.md", IDEA)

        desktop.write("Projects", NOTE)

        git.commitAll(desktop.path, "work")

        // Saved while the remote answered: going back to the last commit took it away.
        desktop.write("Plan.md", WRITTEN_MEANWHILE)

        val pulled = git.pull(desktop.path, null)

        assertEquals(
            listOf<Any?>(true, NOTE, WRITTEN_MEANWHILE, RepositoryState.SAFE),
            listOf(
                messageOf(pulled)?.contains(other = "Projects"),
                desktop.read("Projects"),
                desktop.read("Plan.md"),
                desktop.state()
            )
        )
    }

    // A merge that left the notes as they were here was never committed: every sync after it stopped as interrupted.
    @Test
    fun `a note deleted on one side and edited on the other stays, and the merge ends`() = runBlocking {
        val outcomes = listOf(laptop to desktop, desktop to laptop).map { (deleting, editing) ->
            laptop.write("Ideas.md", "# Ideas\n")
            bothConnected()

            File(deleting, "Plan.md").delete()
            git.commitAll(deleting.path, "work")
            git.push(deleting.path, null)

            editing.write("Plan.md", EDITED)
            git.commitAll(editing.path, "work")

            val pulled = git.pull(editing.path, null)
            val state = editing.state()
            val pushed = git.push(editing.path, null)

            git.pull(deleting.path, null)

            listOf(pulled, state, pushed, editing.read("Plan.md"), deleting.read("Plan.md"))
        }

        assertEquals(
            List(2) {
                listOf<Any?>(Outcome.Success(Unit), RepositoryState.SAFE, Outcome.Success(Unit), EDITED, EDITED)
            },
            outcomes
        )
    }

    @Test
    fun `a clashing note whose conflict copy clashes too keeps the four versions`() = runBlocking {
        // Several notes, as which of the two clashes is settled first hangs on their names.
        val notes = listOf("Plan", "Ideas", "Garden", "Trip", "Budget", "Reading").flatMap {
            listOf("$it.md", "$it (conflict).md")
        }

        notes.forEach { laptop.write(it, "$it, first\n") }
        listOf(laptop, desktop).forEach { git.connect(it.path, url, null) }

        notes.forEach { laptop.write(it, "$it, laptop\n") }
        git.commitAll(laptop.path, "work")
        git.push(laptop.path, null)

        notes.forEach { desktop.write(it, "$it, desktop\n") }
        git.commitAll(desktop.path, "work")
        val pulled = git.pull(desktop.path, null)

        val kept = desktop
            .listFiles()
            .orEmpty()
            .filter { it.isFile }
            .map { it.readText() }

        assertEquals(
            Outcome.Success(Unit) to notes.flatMap { listOf("$it, laptop\n", "$it, desktop\n") }.sorted(),
            pulled to kept.sorted()
        )
    }

    @Test
    fun `a file too large for memory changed on both sides keeps both versions`() = runBlocking {
        // As a video of over 50 MB is to JGit, which reads none of that size whole.
        WindowCacheConfig().apply { streamFileThreshold = SMALL }.install()

        try {
            laptop.write("Talk.mp4", "first".repeat(SMALL))
            listOf(laptop, desktop).forEach { git.connect(it.path, url, null) }

            laptop.write("Talk.mp4", "laptop".repeat(SMALL))
            git.commitAll(laptop.path, "work")
            git.push(laptop.path, null)

            desktop.write("Talk.mp4", "desktop".repeat(SMALL))
            git.commitAll(desktop.path, "work")
            val pulled = git.pull(desktop.path, null)

            assertEquals(
                listOf<Any?>(Outcome.Success(Unit), "laptop".repeat(SMALL), "desktop".repeat(SMALL)),
                listOf(pulled, desktop.read("Talk.mp4"), desktop.read("Talk (conflict).mp4"))
            )
        } finally {
            WindowCacheConfig().install()
        }
    }

    private companion object {
        const val SMALL = 1024
        const val DRAFT = "# Plan\n\nThe laptop's draft.\n"
        const val EDITED = "# Plan\n\nEdited where it was not deleted.\n"
        const val WRITTEN_MEANWHILE = "# Plan\n\nWritten between the commit and the pull.\n"
        const val IDEA = "# Idea\n"
        const val NOTE = "A note named like the remote's folder.\n"
    }
}
