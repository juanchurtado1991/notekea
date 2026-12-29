package app.notekea.sync.data

import app.notekea.core.domain.files.FileLimits
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictChoice
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.RepositoryState
import java.io.File
import java.io.RandomAccessFile
import kotlin.test.Test
import kotlin.test.assertEquals

/** On real repositories: a film grown past what a Git host takes stays whole here, and as it last fitted elsewhere. */
class LargeFileSyncTest : TwoComputers("notekea-large-files") {
    private val done = Outcome.Success(Unit)

    @Test
    fun `the other computer keeps the last version that fitted, and both go on syncing in one line`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        desktop.write("Desktop.md", NOTE)
        laptop.write("Laptop.md", NOTE)

        val synced = listOf(laptop, desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(3) { done }, FILM, true, NOTE, NOTE, 1),
            listOf(
                synced,
                laptop.read(PATH),
                desktop.isGrown(),
                laptop.read("Desktop.md"),
                desktop.read("Laptop.md"),
                parentsOfLast()
            )
        )
    }

    @Test
    fun `the mark another Git dropped is put back before anything is staged`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        sync(desktop)

        Git.open(desktop).use {
            val index = it.repository.lockDirCache()
            index.getEntry(PATH).isAssumeValid = false
            index.write()
            index.commit()
        }

        desktop.write("Desktop.md", NOTE)
        val synced = listOf(desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(2) { done }, FILM, NOTE, true),
            listOf(synced, laptop.read(PATH), laptop.read("Desktop.md"), desktop.isGrown())
        )
    }

    @Test
    fun `one staged by another Git is not committed`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        Git.open(desktop).use { it.add().addFilepattern(PATH).call() }

        val synced = listOf(desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(2) { done }, FILM, true),
            listOf(synced, laptop.read(PATH), desktop.isGrown())
        )
    }

    @Test
    fun `changed on the other computer, it waits in a conflict copy beside the remote's`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        sync(desktop)
        laptop.write(PATH, CUT)
        sync(laptop)

        val synced = sync(desktop)

        assertEquals(
            listOf<Any?>(done, CUT, true, listOf(RelativePath(PATH)), true),
            listOf(
                synced,
                desktop.read(PATH),
                desktop.isGrown(COPY),
                git.conflicts(desktop.path),
                RelativePath(COPY) in git.leftOut(desktop.path).also { sync(desktop) } + git.leftOut(desktop.path)
            )
        )
    }

    @Test
    fun `deleted on the other computer, it stays here and does not go back there`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        desktop.write("Desktop.md", NOTE)
        sync(desktop)
        sync(laptop)
        File(laptop, PATH).delete()
        sync(laptop)

        val synced = listOf(desktop, laptop, desktop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(3) { done }, true, null),
            listOf(synced, desktop.isGrown(), laptop.read(PATH))
        )
    }

    // Going back to the last commit puts back every file that Git sees changed.
    @Test
    fun `a merge that fails and is taken back leaves it whole`() = runBlocking {
        bothWithFilm()
        laptop.write("Projects/Idea.md", NOTE)
        sync(laptop)
        desktop.grow()
        desktop.write("Projects", NOTE)

        val synced = sync(desktop)

        assertEquals(
            listOf<Any?>(true, RepositoryState.SAFE, true, NOTE),
            listOf(synced is Outcome.Failure, desktop.state(), desktop.isGrown(), desktop.read("Projects"))
        )
    }

    @Test
    fun `grown before its first version was pushed, it is whole here and that version is there`() = runBlocking {
        bothWithFilm()
        desktop.write("Talk.mp4", FILM)
        git.commitAll(desktop.path, "offline")
        desktop.grow("Talk.mp4")
        laptop.write("Laptop.md", NOTE)

        val synced = listOf(laptop, desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(3) { done }, FILM, true, NOTE),
            listOf(synced, laptop.read("Talk.mp4"), desktop.isGrown("Talk.mp4"), desktop.read("Laptop.md"))
        )
    }

    // As Notekea did until 2026-12-29: out of the index, its path in the exclude file.
    @Test
    fun `one an older version took out of the repository stays only here, and is not lost to one put back`() =
        runBlocking {
            bothWithFilm()
            desktop.grow()

            Git.open(desktop).use {
                JGitExclude.add(it, listOf(PATH))
                val drop = it.rm().setCached(true).addFilepattern(PATH)
                drop.call()
                it.commit().setMessage("work").call()
            }

            val dropped = listOf(desktop, laptop).map { sync(it) }
            val whileDropped = laptop.read(PATH) to desktop.isGrown()
            laptop.write(PATH, CUT)
            val putBack = listOf(laptop, desktop).map { sync(it) }

            assertEquals(
                listOf<Any?>(List(4) { done }, null to true, CUT, true),
                listOf(dropped + putBack, whileDropped, desktop.read(PATH), desktop.isGrown(COPY))
            )
        }

    @Test
    fun `made to fit again, it is synced again`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        sync(desktop)
        desktop.write(PATH, CUT)

        val synced = listOf(desktop, laptop).map { sync(it) }

        assertEquals(List(2) { done } to CUT, synced to laptop.read(PATH))
    }

    // It was deleted, and no commit had it.
    @Test
    fun `answered with the remote's version, it goes to the vault's trash`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        sync(desktop)
        laptop.write(PATH, CUT)
        listOf(laptop, desktop).forEach { sync(it) }

        val resolved = git.resolve(desktop.path, RelativePath(PATH), ConflictChoice.THEIRS)

        assertEquals(
            listOf<Any?>(done, CUT, false, true),
            listOf(resolved, desktop.read(PATH), File(desktop, COPY).exists(), desktop.isGrown(".trash/$COPY"))
        )
    }

    // Its line was taken for Notekea's, and the film committed.
    @Test
    fun `one the person excluded too stays as it last fitted, and their line stays`() = runBlocking {
        bothWithFilm()
        val exclude = File(desktop, ".git/info/exclude")
        exclude.appendText("\n/$PATH\n")
        desktop.grow()

        val synced = listOf(desktop, laptop).map { sync(it) }
        desktop.write(PATH, CUT)
        val fitted = listOf(desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(4) { done }, CUT, 1),
            listOf(synced + fitted, laptop.read(PATH), exclude.readLines().count { it == "/$PATH" })
        )
    }

    // The old name's version was deleted on the other computer, which got nothing for it.
    @Test
    fun `renamed, its last version that fitted comes back here and stays there`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        sync(desktop)
        File(desktop, PATH).renameTo(File(desktop, "Talk.mp4"))
        val renamed = listOf(desktop, laptop).map { sync(it) }
        val both = listOf(desktop, laptop).map { it.read(PATH) }

        File(desktop, PATH).delete()
        val deleted = listOf(desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(4) { done }, List(2) { FILM }, true, null),
            listOf(renamed + deleted, both, desktop.isGrown("Talk.mp4"), laptop.read(PATH))
        )
    }

    @Test
    fun `going back sets aside only those that Git would write over`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        desktop.grow("Never synced.mp4")
        sync(desktop)

        val reached = Git.open(desktop).use { LargeFiles.reachedBy(it, it.repository.resolve(Constants.HEAD)) }

        assertEquals(setOf(PATH), reached)
    }

    @Test
    fun `once the host holds a version as large, it is synced as any other file`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        sync(desktop)
        laptop.grow(extra = 2)

        Git.open(laptop).use {
            it.add().addFilepattern(PATH).call()
            it.commit().setMessage("as another Git does").call()
        }

        git.push(laptop.path, null)
        val synced = sync(desktop)

        // The copy's name is new to the host: only the film is synced again.
        val leftOut = Git.open(desktop).use { JGitExclude.leftOut(it) }

        assertEquals(
            listOf<Any?>(done, FileLimits.MAX_SYNCED_BYTES + 2, FileLimits.MAX_SYNCED_BYTES + 1, listOf(COPY)),
            listOf(synced, File(desktop, PATH).length(), File(desktop, COPY).length(), leftOut)
        )
    }

    private suspend fun bothWithFilm() {
        laptop.write(PATH, FILM)
        listOf(laptop, desktop).forEach { git.connect(it.path, url, null) }
    }

    private suspend fun sync(vault: File): Outcome<Unit, *> =
        listOf(git.commitAll(vault.path, "work"), git.pull(vault.path, null), git.push(vault.path, null))
            .let { steps -> steps.firstOrNull { it is Outcome.Failure } ?: done }

    private fun parentsOfLast(): Int = Git.open(laptop).use {
        val last = it.repository.resolve(Constants.HEAD)
        it.repository.parseCommit(last).parentCount
    }

    private fun File.grow(path: String = PATH, extra: Long = 1) = RandomAccessFile(File(this, path), "rw").use {
        it.setLength(FileLimits.MAX_SYNCED_BYTES + extra)
    }

    private fun File.isGrown(path: String = PATH): Boolean = File(this, path).length() > FileLimits.MAX_SYNCED_BYTES

    private companion object {
        const val PATH = "Film.mp4"
        const val COPY = "Film (conflict).mp4"
        const val FILM = "A short cut."
        const val CUT = "Another cut."
        const val NOTE = "# Note\n"
    }
}
