package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.FileLimits
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.ConflictChoice
import java.io.File
import java.io.RandomAccessFile
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.lib.Repository

/** What the vault's rules keep on this computer never reaches the remote, whatever the other devices do. */
class SyncKeepsPrivateTest : TwoComputers("notekea-private") {
    private fun connect(vault: File) = runBlocking { git.connect(vault.path, url, null) }

    private fun sync(vault: File) = runBlocking { SyncCycle.run(git, vault.path, null) }

    private fun resolve(note: String, choice: ConflictChoice) =
        runBlocking { git.resolve(desktop.path, RelativePath(note), choice) }

    private fun shared(): Map<String, String> = Git.open(remote).use { bare ->
        val repository = bare.repository
        val main = repository.resolve("refs/heads/main")
        GitTree.filesOf(repository, main).mapValues { repository.open(it.value.blob).bytes.decodeToString() }
    }

    private fun secrets(): List<String> = shared().filterValues { SECRET in it }.keys.sorted()

    private fun File.git(vararg words: String) {
        val exit = ProcessBuilder("git", "-c", "user.name=Ana", "-c", "user.email=ana@example.com", *words)
            .directory(this)
            .redirectErrorStream(true)
            .start()
            .apply { inputStream.readAllBytes() }
            .waitFor()

        check(exit == 0) { words.joinToString(" ") }
    }

    @Test
    fun `a gitignore of each side keeps out what either one did`() {
        laptop.write(".gitignore", "*.log\n")
        connect(laptop)
        desktop.write(".gitignore", "Private/\n")
        desktop.write("Private/Diary.md", SECRET)

        connect(desktop)
        val first = sync(desktop)
        laptop.write(".gitignore", "*.log\n*.tmp\n")
        sync(laptop)
        desktop.write(".gitignore", "Private/\n*.log\n*.bak\n")
        val second = List(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(
                emptyList<String>(),
                null,
                listOf(null, null),
                SECRET,
                "*.log\nPrivate/\n*.tmp\n*.bak\n",
                setOf(".gitignore")
            ),
            listOf(
                secrets(),
                first,
                second,
                desktop.read("Private/Diary.md"),
                shared()[".gitignore"],
                shared().keys
            )
        )
    }

    @Test
    fun `what another device stops ignoring stays here, and the person is told`() {
        laptop.write(".gitignore", "Private/\nDraft.md\n*.log\n")
        laptop.write("Home.md", "# Home")
        connect(laptop)
        connect(desktop)
        desktop.write("Private/Diary.md", SECRET)
        desktop.write("Draft.md", SECRET)
        desktop.write("Trips/Draft.md", SECRET)
        desktop.write("Trips/Day.log", SECRET)

        laptop.write(".gitignore", "*.log\n")
        sync(laptop)
        val synced = List(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(emptyList<String>(), listOf(null, null)),
            listOf(secrets(), synced)
        )
    }

    @Test
    fun `a private note in conflict stays private when both are kept`() {
        meetPrivate("Draft.md")

        resolve("Draft.md", ConflictChoice.BOTH)
        val synced = sync(desktop)

        assertEquals(
            listOf<Any?>(emptyList<String>(), null, SECRET, "# Theirs"),
            listOf(secrets(), synced, desktop.read("Draft (mine).md"), desktop.read("Draft.md"))
        )
    }

    @Test
    fun `the next conflict of a note is shared, though the one before was private`() {
        meetPrivate("Draft.md")
        resolve("Draft.md", ConflictChoice.THEIRS)

        desktop.write("Draft.md", "# Mine now")
        laptop.write("Draft.md", "# Theirs again")
        sync(laptop)
        sync(desktop)

        val isToldAsPrivate = runBlocking { git.isKeptHere(desktop.path, RelativePath("Draft.md")) }
        assertEquals("# Mine now" to false, shared()["Draft (conflict).md"] to isToldAsPrivate)
    }

    @Test
    fun `a conflict is shared, though a private one of its name was deleted by hand`() {
        meetPrivate("Draft.md")
        File(desktop, "Draft (conflict).md").delete()
        laptop.write("Draft.md", "# Theirs again")
        sync(laptop)
        var isSaved = false

        val saving = Repository.getGlobalListenerList().addRefsChangedListener {
            if (it.repository.exactRef("refs/notekea/moving") == null || isSaved) return@addRefsChangedListener
            isSaved = true
            desktop.write("Draft.md", "# Saved meanwhile")
        }

        sync(desktop)
        saving.remove()
        sync(desktop)

        assertEquals("# Saved meanwhile", shared()["Draft (conflict).md"])
    }

    @Test
    fun `a note shared since is shared too when it is deleted and written again`() {
        meetPrivate("Draft.md")
        resolve("Draft.md", ConflictChoice.THEIRS)
        File(desktop, "Draft.md").delete()
        sync(desktop)

        desktop.write("Draft.md", "# Written again")
        sync(desktop)

        assertEquals("# Written again", shared()["Draft.md"])
    }

    @Test
    fun `a note written by hand under the name of a private copy already settled is shared`() {
        meetPrivate("Draft.md")
        resolve("Draft.md", ConflictChoice.THEIRS)

        desktop.write("Draft (conflict).md", "# By hand")
        sync(desktop)

        assertEquals("# By hand", shared()["Draft (conflict).md"])
    }

    // The remote brings a note where this computer has one its rules leave out.
    private fun meetPrivate(note: String) {
        laptop.write(".gitignore", "$note\n")
        connect(laptop)
        connect(desktop)
        desktop.write(note, SECRET)
        laptop.write(".gitignore", "\n")
        laptop.write(note, "# Theirs")
        sync(laptop)
        sync(desktop)
    }

    @Test
    fun `a gitignore that lists what to sync shares neither the trash nor a note it leaves out`() {
        laptop.write(".gitignore", "*\n!*/\n!*.md\n!.gitignore\nDraft.md\n")
        laptop.write("Home.md", "# Home")
        laptop.write(".trash/Gone.md", SECRET)
        connect(laptop)
        connect(desktop)
        desktop.write("Draft.md", SECRET)
        laptop.write("Draft.md", "# Theirs")
        laptop.git("add", "-f", "Draft.md")
        sync(laptop)

        val synced = List(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(emptyList<String>(), listOf(null, null), SECRET),
            listOf(secrets(), synced, desktop.read("Draft (conflict).md"))
        )
    }

    @Test
    fun `what another Git staged of the trash or over the limit is not shared`() {
        laptop.write("Home.md", "# Home")
        connect(laptop)
        laptop.write(".trash/Gone.md", SECRET)
        RandomAccessFile(File(laptop, "Film.mp4"), "rw").use { it.setLength(FileLimits.MAX_SYNCED_BYTES + 1) }
        laptop.git("add", "-f", ".trash/Gone.md", "Film.mp4")
        laptop.write("New.md", "# New")

        val synced = sync(laptop)

        assertEquals(null to setOf("Home.md", "New.md"), synced to shared().keys)
    }

    @Test
    fun `a private note saved again while a sync writes the vault stays private`() {
        laptop.write(".gitignore", "Draft.md\n")
        connect(laptop)
        connect(desktop)
        desktop.write("Draft.md", SECRET)
        laptop.write(".gitignore", "\n")
        laptop.write("Draft.md", "# Theirs")
        repeat(NOTES) { laptop.write("Aa/$it.md", "$it") }
        sync(laptop)
        val copy = File(desktop, "Draft (conflict).md")

        val program = thread {
            while (!copy.exists() && !File(desktop, "Aa/${NOTES - 1}.md").exists()) Thread.sleep(1)
            if (!File(desktop, "Draft.md").exists()) desktop.write("Draft.md", "$SECRET, saved again")
        }

        val synced = sync(desktop)
        program.join()
        sync(desktop)

        assertEquals(emptyList<String>() to null, secrets() to synced)
    }

    @Test
    fun `a private note whose name differs in capitals from one the remote brings stays private`() {
        laptop.write("Home.md", "# Home")
        connect(laptop)
        connect(desktop)
        val isOneName = File(desktop, "HOME.md").exists()
        if (!isOneName) return
        desktop.write(".git/info/exclude", "Private.md\n")
        desktop.write("Private.md", SECRET)
        laptop.write("private.md", "# Theirs")
        sync(laptop)

        val synced = List(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(emptyList<String>(), listOf(null, null), "# Theirs"),
            listOf(secrets(), synced, desktop.read("private.md"))
        )
    }

    @Test
    fun `text Git was told not to look at is neither shared nor lost`() {
        listOf("Skipped.md", "Assumed.md").forEach { laptop.write(it, "# One") }
        connect(laptop)
        connect(desktop)
        desktop.git("update-index", "--skip-worktree", "Skipped.md")
        desktop.git("update-index", "--assume-unchanged", "Assumed.md")
        listOf("Skipped.md", "Assumed.md").forEach { desktop.write(it, "$SECRET of $it") }
        listOf("Skipped.md", "Assumed.md").forEach { laptop.write(it, "# Two") }
        sync(laptop)

        val synced = List(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(emptyList<String>(), listOf(null, null), "$SECRET of Skipped.md", "$SECRET of Assumed.md"),
            listOf(
                secrets(),
                synced,
                desktop.read("Skipped (conflict).md"),
                desktop.read("Assumed (conflict).md")
            )
        )
    }

    @Test
    fun `a sync killed once it wrote the new rules still keeps the note they left out`() {
        laptop.write(".gitignore", "Draft.md\n")
        connect(laptop)
        connect(desktop)
        desktop.write("Draft.md", SECRET)
        laptop.write(".gitignore", "\n")
        laptop.write("Draft.md", "# Theirs")
        sync(laptop)
        val left = File(root, "Killed")

        // The index is written once the files are, and before the branch.
        val killing = Repository.getGlobalListenerList().addIndexChangedListener {
            val isWritten = it.repository.directory.parentFile == desktop && desktop.read(".gitignore") == "\n"
            if (isWritten && !left.exists()) desktop.copyRecursively(left)
        }

        sync(desktop)
        killing.remove()
        desktop.deleteRecursively()
        left.renameTo(desktop)
        File(desktop, ".git/index.lock").delete()
        File(desktop, "Draft (conflict).md").renameTo(File(desktop, "Draft.md"))

        val synced = List(2) { sync(desktop) }

        assertEquals(
            listOf<Any?>(emptyList<String>(), listOf(null, null)),
            listOf(secrets(), synced)
        )
    }

    @Test
    fun `a private note of a connection that failed comes back under its own name`() {
        laptop.write("Draft.md", "# Theirs")
        connect(laptop)
        desktop.write(".gitignore", "Draft.md\n")
        desktop.write("Draft.md", SECRET)

        val failed = runBlocking { git.connect(desktop.path, url, null) { error("the settings cannot be kept") } }
        val again = connect(desktop)

        assertEquals(
            listOf<Any?>(true, Outcome.Success(Unit), emptyList<String>(), SECRET),
            listOf(failed is Outcome.Failure, again, secrets(), desktop.read("Draft (conflict).md"))
        )
    }

    private companion object {
        const val SECRET = "Only for this computer"
        const val NOTES = 1500
    }
}
