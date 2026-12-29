package app.notekea.sync.data

import app.notekea.core.domain.files.FileLimits
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.sync.domain.ConflictChoice
import app.notekea.sync.domain.RepairChoice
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
    fun `the other computer keeps the last version that fitted, and both go on syncing`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        desktop.write("Desktop.md", NOTE)
        laptop.write("Laptop.md", NOTE)

        val synced = listOf(laptop, desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(3) { done }, FILM, true, NOTE, NOTE),
            listOf(
                synced,
                laptop.read(PATH),
                desktop.isGrown(),
                laptop.read("Desktop.md"),
                desktop.read("Laptop.md")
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
        val kept = laptop.read(PATH)
        File(laptop, PATH).delete()
        sync(laptop)

        val synced = listOf(desktop, laptop, desktop).map { sync(it) }

        assertEquals(
            listOf<Any?>(FILM, List(3) { done }, true, null),
            listOf(kept, synced, desktop.isGrown(), laptop.read(PATH))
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
        listOf(desktop, laptop).forEach { sync(it) }
        val kept = laptop.read(PATH)
        desktop.write(PATH, CUT)

        val synced = listOf(desktop, laptop).map { sync(it) }

        assertEquals(listOf(FILM, List(2) { done }, CUT), listOf(kept, synced, laptop.read(PATH)))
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
    fun `once the host holds a version as large, it is synced as any other file`() = runBlocking {
        bothWithFilm()
        }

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

    // A replay writes every version of our commits, one after another.
    @Test
    fun `changed and changed back offline before it grew, it is whole here`() = runBlocking {
        bothWithFilm()

        listOf(CUT, FILM).forEach {
            desktop.write(PATH, it)
            git.commitAll(desktop.path, "offline")
        }

        desktop.grow()
        laptop.write("Laptop.md", NOTE)

        val synced = listOf(laptop, desktop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(2) { done }, true, NOTE),
            listOf(synced, desktop.isGrown(), desktop.read("Laptop.md"))
        )
    }

    @Test
    fun `its folder renamed and a note given the folder's name, both stay`() = runBlocking {
        bothWithFilm(IN_FOLDER)
        desktop.grow(IN_FOLDER)
        sync(desktop)
        File(desktop, "Media").renameTo(File(desktop, "Old"))
        desktop.write("Media", NOTE)

        val synced = listOf(desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(2) { done }, NOTE, NOTE, true),
            listOf(synced, desktop.read("Media"), laptop.read("Media"), desktop.isGrown("Old/Film.mp4"))
        )
    }

    @Test
    fun `its folder replaced by a note on the other computer, both stay`() = runBlocking {
        bothWithFilm(IN_FOLDER)
        desktop.grow(IN_FOLDER)
        sync(desktop)
        File(laptop, "Media").deleteRecursively()
        laptop.write("Media", NOTE)

        val synced = listOf(laptop, desktop, desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(4) { done }, NOTE, NOTE, true),
            listOf(synced, laptop.read("Media"), desktop.read("Media"), desktop.isGrown())
        )
    }

    @Test
    fun `its line taken out of the exclude file, the other computer's change does not write over it`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        sync(desktop)
        File(desktop, ".git/info/exclude").writeText("")
        laptop.write(PATH, CUT)

        val synced = listOf(laptop, desktop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(2) { done }, CUT, true),
            listOf(synced, desktop.read(PATH), desktop.isGrown(COPY))
        )
    }

    @Test
    fun `with the index built again, the other computer keeps the last version that fitted`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        sync(desktop)
        File(desktop, ".git/index").delete()

        val synced = listOf(desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(2) { done }, FILM, true),
            listOf(synced, laptop.read(PATH), desktop.isGrown())
        )
    }

    @Test
    fun `grown and renamed before any sync, the other computer keeps the last version that fitted`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        File(desktop, PATH).renameTo(File(desktop, "Talk.mp4"))

        val synced = listOf(desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(2) { done }, FILM, true),
            listOf(synced, laptop.read(PATH), desktop.isGrown("Talk.mp4"))
        )
    }

    // On macOS and Windows the old name still answers.
    @Test
    fun `renamed only in case, it is whole here and the other computer keeps its version`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        sync(desktop)
        File(desktop, PATH).renameTo(File(desktop, "film.mp4"))
        laptop.write("Laptop.md", NOTE)

        val synced = listOf(laptop, desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(3) { done }, FILM, true),
            listOf(synced, laptop.read(PATH), desktop.isGrown("film.mp4"))
        )
    }

    @Test
    fun `its folder renamed, the small files in it do not come back`() = runBlocking {
        laptop.write("Media/Talk.mp4", CUT)
        bothWithFilm(IN_FOLDER)
        desktop.grow(IN_FOLDER)
        File(desktop, "Media").renameTo(File(desktop, "Old"))

        val synced = listOf(desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(2) { done }, FILM, null, CUT),
            listOf(synced, laptop.read(IN_FOLDER), laptop.read("Media/Talk.mp4"), laptop.read("Old/Talk.mp4"))
        )
    }

    @Test
    fun `deleted here, it is deleted on the other computer`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        listOf(desktop, laptop).forEach { sync(it) }
        val kept = laptop.read(PATH)
        File(desktop, PATH).delete()

        val synced = listOf(desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(FILM, List(2) { done }, null, false),
            listOf(kept, synced, laptop.read(PATH), File(desktop, PATH).exists())
        )
    }

    // Set aside while the other computer's changes came in.
    @Test
    fun `left aside by the app closing, it comes back with the next sync`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        sync(desktop)
        val aside = File(desktop, ".git/notekea-large/$PATH")
        aside.parentFile.mkdirs()
        File(desktop, PATH).renameTo(aside)

        val synced = listOf(desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(List(2) { done }, FILM, true),
            listOf(synced, laptop.read(PATH), desktop.isGrown())
        )
    }

    @Test
    fun `a sync cut short and repaired leaves it whole, whichever side is kept`() = runBlocking {
        bothWithFilm()
        desktop.grow()
        sync(desktop)

        val repaired = RepairChoice.entries.map { choice ->
            Git.open(desktop).use {
                val last = it.repository.resolve(Constants.HEAD)
                File(desktop, ".git/MERGE_HEAD").writeText(last.name)
            }

            val cut = desktop.state()
            listOf(cut, git.repair(desktop.path, choice), desktop.state(), desktop.isGrown())
        }

        val each = listOf(RepositoryState.MERGING_RESOLVED, done, RepositoryState.SAFE, true)
        assertEquals(listOf(each, each) to FILM, repaired to laptop.read(PATH))
    }

    // The other remote has a film of that name too.
    @Test
    fun `after another remote that could not be kept, nothing of it is lost`() = runBlocking {
        val other = File(root, "other.git")

        Git
            .init()
            .setBare(true)
            .setDirectory(other)
            .setInitialBranch("main")
            .call()
            .close()

        val third = File(root, "Third").apply { mkdirs() }
        third.write(PATH, CUT)
        git.connect(third.path, other.toURI().toString(), null)

        bothWithFilm()
        desktop.grow()
        sync(desktop)

        val tried = git.connect(desktop.path, other.toURI().toString(), null) { error("Not kept") }
        val synced = listOf(desktop, laptop).map { sync(it) }

        assertEquals(
            listOf<Any?>(true, List(2) { done }, FILM, FILM, true),
            listOf(tried is Outcome.Failure, synced, laptop.read(PATH), desktop.read(PATH), desktop.isGrown(COPY))
        )
    }

    private suspend fun bothWithFilm(path: String = PATH) {
        laptop.write(path, FILM)
        listOf(laptop, desktop).forEach { git.connect(it.path, url, null) }
    }

    private suspend fun sync(vault: File): Outcome<Unit, *> =
        listOf(git.commitAll(vault.path, "work"), git.pull(vault.path, null), git.push(vault.path, null))
            .let { steps -> steps.firstOrNull { it is Outcome.Failure } ?: done }

    private fun File.grow(path: String = PATH, extra: Long = 1) = RandomAccessFile(File(this, path), "rw").use {
        it.setLength(FileLimits.MAX_SYNCED_BYTES + extra)
    }

    private fun File.isGrown(path: String = PATH): Boolean = File(this, path).length() > FileLimits.MAX_SYNCED_BYTES

    private companion object {
        const val PATH = "Film.mp4"
        const val IN_FOLDER = "Media/Film.mp4"
        const val COPY = "Film (conflict).mp4"
        const val FILM = "A short cut."
        const val CUT = "Another cut."
        const val NOTE = "# Note\n"
    }
}
