package app.notekea.sync.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.FileLimits
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.SyncError
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.treewalk.TreeWalk
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/**
 * On real repositories: a repository inside the vault must not be committed as a gitlink, a change that leaves nothing
 * to commit must make no empty commit, and a lock left by a killed sync must not block it for good.
 */
class JGitCommitTest {
    private val vault = Files.createTempDirectory("notekea-commit").toFile()
    private val git = JGitRepository(JvmAppDispatchers(), Clock.System, NoteLocks())

    @AfterTest
    fun tearDown() {
        vault.deleteRecursively()
    }

    private fun write(
        path: String,
        text: String
    ) = File(vault, path).apply { parentFile.mkdirs() }.writeText(text)

    private fun head() = Git.open(vault).use { it.repository.resolve(Constants.HEAD) }

    private fun committed(path: String): Boolean = Git.open(vault).use {
        val tree = it.repository.parseCommit(it.repository.resolve(Constants.HEAD)).tree

        TreeWalk
            .forPath(it.repository, path, tree)
            ?.use { true } ?: false
    }

    private fun committedText(path: String): String = Git.open(vault).use {
        val tree = it.repository.parseCommit(it.repository.resolve(Constants.HEAD)).tree
        TreeWalk.forPath(it.repository, path, tree).use { walk ->
            val file = it.repository.open(walk.getObjectId(0))
            file.bytes.decodeToString()
        }
    }

    private suspend fun commit(): Outcome<Unit, SyncError> = git.commitAll(
        vault.path,
        "work"
    )

    private suspend fun started() {
        write("Plan.md", "# Plan\n")
        Git
            .init()
            .setDirectory(vault)
            .call()
            .close()
        commit()
    }

    @Test
    fun `a folder holding a repository of its own is left out, and the rest is committed`() = runBlocking {
        Git
            .init()
            .setDirectory(File(vault, "Code"))
            .call()
            .use { nested ->
                write("Code/README.md", "# Code\n")
                nested.add().addFilepattern(".").call()
                nested.commit().setMessage("code").call()
            }

        started()

        assertEquals(
            listOf(true, false, true),
            listOf(
                committed("Plan.md"),
                committed("Code"),
                "/Code" in File(vault, ".git/info/exclude").readLines()
            )
        )
    }

    @Test
    fun `a pattern already in the exclude file is not written again`() = runBlocking {
        started()
        val path = "Film [1].mp4"

        Git.open(vault).use {
            JGitExclude.add(it, listOf(path))
            JGitExclude.add(it, listOf(path))
        }

        assertEquals(
            listOf("/Film \\[1\\].mp4"),
            File(vault, ".git/info/exclude").readLines().filter { "Film" in it }
        )
    }

    @Test
    fun `a change that leaves nothing to commit makes no commit`() = runBlocking {
        started()
        val before = head()

        // A new file over the host's limit is left out: the status was not clean, and nothing is left to commit.
        RandomAccessFile(File(vault, "Film.mp4"), "rw").use {
            it.setLength(FileLimits.MAX_SYNCED_BYTES + 1)
        }

        assertEquals(
            Outcome.Success(Unit) to before,
            commit() to head()
        )
    }

    // The code review of 2026-11-22: only new files were measured, so a synced one that grew
    // past the limit was committed. Then it was taken out of the repository, and so deleted on every other device.
    @Test
    fun `a file already committed that grows past the limit stays in the repository as it last fitted`() = runBlocking {
        started()
        val film = File(vault, "Film.mp4")

        write("Film.mp4", "A short cut.")

        commit()
        val wasCommitted = committed("Film.mp4")

        RandomAccessFile(film, "rw").use { it.setLength(FileLimits.MAX_SYNCED_BYTES + 1) }

        commit()
        val left = head()
        commit()

        assertEquals(
            listOf<Any?>(true, "A short cut.", true, left),
            listOf(
                wasCommitted,
                committedText("Film.mp4"),
                film.length() > FileLimits.MAX_SYNCED_BYTES,
                head()
            )
        )
    }

    // The dialog that tells the person (the code review of 2026-11-22) names what a commit left out. They wait with
    // the repository, so the app closing, or the commit failing afterwards, does not lose them (2026-11-23).
    @Test
    fun `the files left out for their size wait with the repository until the person read them`() = runBlocking {
        started()

        RandomAccessFile(File(vault, "Film.mp4"), "rw").use {
            it.setLength(FileLimits.MAX_SYNCED_BYTES + 1)
        }

        commit()

        val reopened = JGitRepository(JvmAppDispatchers(), Clock.System, NoteLocks())

        val waiting = reopened.leftOut(vault.path)

        reopened.acknowledgeLeftOut(vault.path, waiting)

        assertEquals(
            listOf(listOf(RelativePath("Film.mp4")), emptyList()),
            listOf(waiting, git.leftOut(vault.path))
        )
    }

    // Only ever added to the exclude file, what was left out once was never synced again.
    @Test
    fun `a file compressed below the limit and a folder no longer a repository are synced again`() = runBlocking {
        val exclude = File(vault, ".git/info/exclude")
        val film = File(vault, "Film [1].mp4")
        val nested = File(vault, "Code/.git")

        started()

        // The person's own line stays, though its file is small.
        exclude.appendText("/Mine.md\n")
        write("Mine.md", "Only here.\n")
        write("Code/README.md", "# Code\n")

        Git
            .init()
            .setDirectory(nested.parentFile)
            .call()
            .use {
                it.add().addFilepattern(".").call()
                it.commit().setMessage("code").call()
            }

        RandomAccessFile(film, "rw").use { it.setLength(FileLimits.MAX_SYNCED_BYTES + 1) }

        val paths = listOf(film.name, "Code/README.md", "Mine.md")

        commit()
        val whileLeftOut = paths.map { committed(it) }
        val excluded = exclude.readText()

        commit()
        val excludedAgain = exclude.readText()

        RandomAccessFile(film, "rw").use { it.setLength(1) }
        nested.renameTo(File(vault, ".git/no-longer-nested"))
        commit()

        assertEquals(
            listOf(listOf(false, false, false), listOf(true, true, false), excluded),
            listOf(whileLeftOut, paths.map { committed(it) }, excludedAgain)
        )
    }

    @Test
    fun `a lock left by a sync killed minutes ago is removed, a fresh one is not`() = runBlocking {
        started()
        val before = head()
        val lock = File(vault, ".git/index.lock")

        lock.writeText("")

        write("Plan.md", "# Plan\n\nWhile a sync holds the lock.\n")

        val whileHeld = commit() is Outcome.Failure
        lock.setLastModified(System.currentTimeMillis() - 10.minutes.inWholeMilliseconds)

        assertEquals(
            listOf(true, Outcome.Success(Unit), true, false),
            listOf(whileHeld, commit(), head() != before, lock.exists())
        )
    }
}
