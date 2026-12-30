package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.feature.sync.domain.SyncError
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.dircache.DirCacheEntry
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.FileMode

class CaseTwinsTest : TwoComputers("notekea-case-twins") {
    // Runs on this computer's own disk: macOS and Windows stop, Linux keeps both.
    @Test
    fun `a pull never writes one note over the other`() = runBlocking {
        bothConnected()
        laptop.commitUnchecked("Ideas.md" to UPPER, "ideas.md" to LOWER)
        val isCaseTold = Git.open(desktop).use { CaseTwins.isCaseTold(it.repository) }

        val pulled = git.pull(desktop.path, null)
        val names = (pulled.errorOrNull() as? SyncError.SameNames)?.names

        val expected = if (isCaseTold) listOf(true, UPPER, LOWER) else listOf(false, null, null)

        assertEquals(
            expected to !isCaseTold,
            listOf(pulled is Outcome.Success, desktop.read("Ideas.md"), desktop.read("ideas.md")) to
                (names == listOf("Ideas.md", "ideas.md"))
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

    private fun File.bring() = Git.open(this).use {
        it.fetch().call()
        val theirs = it.repository.resolve("${JGitBranches.REMOTE_REFS}main")
        JGitMerge(it, isCaseTold = false) { message -> JGitCommit.all(it, removals, message) }.bring(theirs)
    }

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
