package app.notekea.sync.data

import app.notekea.core.domain.files.FileLimits
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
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

    private fun File.grow(path: String = PATH) = RandomAccessFile(File(this, path), "rw").use {
        it.setLength(FileLimits.MAX_SYNCED_BYTES + 1)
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
