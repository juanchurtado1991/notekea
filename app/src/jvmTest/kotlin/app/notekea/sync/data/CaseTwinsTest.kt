package app.notekea.sync.data

import app.notekea.core.domain.Outcome
import app.notekea.sync.domain.SyncError
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.dircache.DirCacheEntry
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.FileMode
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Two notes whose names differ only in case, made where the disk tells them apart: elsewhere they are one file, and one
 * of them was lost to every computer at the next commit.
 */
class CaseTwinsTest : TwoComputers("notekea-case-twins") {
    // On this computer's own disk, whichever it is: macOS and Windows stop, Linux has both.
    @Test
    fun `a pull never writes one note over the other`() = runBlocking {
        bothConnected()
        laptop.commitUnchecked("Ideas.md" to UPPER, "ideas.md" to LOWER)
        val isCaseTold = Git.open(desktop).use { CaseTwins.isCaseTold(it) }

        val pulled = git.pull(desktop.path, null)
        val message = (pulled.errorOrNull() as? SyncError.Failed)?.message.orEmpty()

        val expected = if (isCaseTold) listOf(true, UPPER, LOWER) else listOf(false, null, null)

        assertEquals(
            expected to !isCaseTold,
            listOf(pulled is Outcome.Success, desktop.read("Ideas.md"), desktop.read("ideas.md")) to
                message.endsWith("Ideas.md, ideas.md")
        )
    }

    @Test
    fun `where the disk tells no case apart, one of each side stops before a file is touched`() = runBlocking {
        bothConnected()
        laptop.commitUnchecked("Ideas.md" to UPPER)
        desktop.write("ideas.md", LOWER)

        val failure = assertFailsWith<IllegalStateException> { desktop.bring() }

        assertEquals(
            Triple(true, LOWER, null),
            Triple(
                failure.message.orEmpty().endsWith("Ideas.md, ideas.md"),
                desktop.read("ideas.md"),
                desktop.list().orEmpty().find { it == "Ideas.md" }
            )
        )
    }

    // The old name was taken for gone, as one side has it no more, and its edit was written over the renamed note.
    @Test
    fun `where the disk tells no case apart, a note renamed in case on one side and edited on the other stops`() =
        runBlocking {
            laptop.write("Ideas.md", UPPER)
            laptop.write("tasks.md", UPPER)
            bothConnected()
            laptop.commitUnchecked("Ideas.md" to LOWER, "Tasks.md" to LOWER, removed = "tasks.md")
            File(desktop, "Ideas.md").delete()
            desktop.write("ideas.md", EDITED)
            desktop.write("tasks.md", EDITED)

            val failure = assertFailsWith<IllegalStateException> { desktop.bring() }

            assertEquals(
                Triple(true, EDITED, EDITED),
                Triple(
                    failure.message.orEmpty().endsWith("Ideas.md, Tasks.md, ideas.md, tasks.md"),
                    desktop.read("ideas.md"),
                    desktop.read("tasks.md")
                )
            )
        }

    @Test
    fun `where the disk tells no case apart, a note renamed only in case is brought in`() = runBlocking {
        laptop.write("Ideas.md", UPPER)
        bothConnected()
        laptop.commitUnchecked("ideas.md" to UPPER, removed = "Ideas.md")

        desktop.bring()

        val notes = desktop.list().orEmpty().filter { it.endsWith(".md") }
        assertEquals(setOf("Plan.md", "ideas.md"), notes.toSet())
    }

    private suspend fun bothConnected() {
        laptop.write("Plan.md", "# Plan\n")
        listOf(laptop, desktop).forEach { git.connect(it.path, url, null) }
    }

    /** The remote's commit brought in as on a disk that tells no case apart. */
    private fun File.bring() = Git.open(this).use {
        it.fetch().call()
        val theirs = it.repository.resolve("${JGitBranches.REMOTE_REFS}main")
        JGitMerge(it, isCaseTold = false) { message -> JGitCommit.all(it, message) }.bring(theirs)
    }

    /** Committed and pushed without the files, as this disk may not hold both. */
    private suspend fun File.commitUnchecked(vararg files: Pair<String, String>, removed: String? = null) {
        Git.open(this).use { opened ->
            val index = opened.repository.lockDirCache()
            val builder = index.builder()
            val replaced = files.map { it.first } + removed
            val kept = (0 until index.entryCount).map(index::getEntry).filter { it.pathString !in replaced }
            kept.forEach(builder::add)

            opened.repository.newObjectInserter().use { inserter ->
                files.forEach { (path, text) ->
                    val entry = DirCacheEntry(path)
                    entry.fileMode = FileMode.REGULAR_FILE
                    entry.setObjectId(inserter.insert(Constants.OBJ_BLOB, text.encodeToByteArray()))
                    builder.add(entry)
                }

                inserter.flush()
            }

            builder.commit()
            opened.commit().setMessage("work").call()
        }

        git.push(path, null)
    }

    private companion object {
        const val UPPER = "# The first\n"
        const val LOWER = "# The second\n"
        const val EDITED = "# Edited here\n"
    }
}
