package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.feature.sync.domain.SyncError
import java.io.File
import java.nio.file.FileSystems
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.events.ListenerHandle
import org.eclipse.jgit.lib.Repository

/** Another program saves, or the disk fails, between the instant a pull reads the vault and the one it writes it. */
class SyncMeanwhileTest : TwoComputers("notekea-meanwhile") {
    @Test
    fun `a note another program saves while a pull changes it is kept beside the remote's`() {
        laptop.write("Plan.md", "# Plan")
        bothConnected()
        laptop.write("Plan.md", "# Their plan")
        sync(laptop)

        val saving = onceMoving { desktop.write("Plan.md", "# Saved in Obsidian") }
        sync(desktop)
        saving.remove()

        assertEquals(
            mapOf("Plan.md" to "# Their plan", "Plan (conflict).md" to "# Saved in Obsidian"),
            desktop.notes()
        )
    }

    @Test
    fun `a note another program saves while a pull deletes it stays`() {
        laptop.write("Home.md", "# Home")
        laptop.write("Trips/Lima.md", "# Lima")
        bothConnected()
        File(laptop, "Trips/Lima.md").delete()
        sync(laptop)

        val saving = onceMoving { desktop.write("Trips/Lima.md", "# Saved in Obsidian") }
        sync(desktop)
        saving.remove()

        assertEquals(mapOf("Home.md" to "# Home", "Trips/Lima.md" to "# Saved in Obsidian"), desktop.notes())
    }

    @Test
    fun `a note another program creates where a pull writes one is kept beside it`() {
        laptop.write("Home.md", "# Home")
        bothConnected()
        laptop.write("Plan.md", "# Their plan")
        sync(laptop)

        val saving = onceMoving { desktop.write("Plan.md", "# Created in Obsidian") }
        sync(desktop)
        saving.remove()

        assertEquals(
            mapOf(
                "Home.md" to "# Home",
                "Plan.md" to "# Their plan",
                "Plan (conflict).md" to "# Created in Obsidian"
            ),
            desktop.notes()
        )
    }

    @Test
    fun `an ignored note is set aside under the name it is kept out by, also when a pull frees another`() {
        laptop.write(".gitignore", "Draft.md\n")
        laptop.write("Draft (conflict).md", "# An old copy")
        bothConnected()
        desktop.write("Draft.md", "# Private")
        laptop.write(".gitignore", "")
        laptop.write("Draft.md", "# Shared")
        File(laptop, "Draft (conflict).md").delete()
        sync(laptop)

        repeat(2) { sync(desktop) }
        sync(laptop)

        assertEquals(listOf(true, mapOf("Draft.md" to "# Shared")), listOf("# Private" in texts(), laptop.notes()))
    }

    @Test
    fun `a pull cut short once it brought the list of ignored files still shares none of them`() {
        laptop.write(".gitignore", "Draft.md\n")
        laptop.write("Draft (conflict).md", "# An old copy")
        bothConnected()
        desktop.write("Draft.md", "# Private")
        laptop.write(".gitignore", "")
        laptop.write("Draft.md", "# Shared")
        laptop.write("Alps.md/In a folder.md", "# Alps")
        File(laptop, "Draft (conflict).md").delete()
        sync(laptop)

        // A file where the pull writes a folder stops it: only .gitignore is before it in the alphabet.
        val blocking = onceMoving { desktop.write("Alps.md", "# In the way") }
        val stopped = sync(desktop)
        blocking.remove()
        File(desktop, "Alps.md").delete()
        repeat(2) { sync(desktop) }
        sync(laptop)

        assertEquals(
            listOf(true, true, mapOf("Draft.md" to "# Shared", "Alps.md/In a folder.md" to "# Alps")),
            listOf(stopped != null, "# Private" in texts(), laptop.notes())
        )
    }

    @Test
    fun `a first connection that fails gives the ignored notes back, the same as the remote's or not`() {
        laptop.write("Diary.md", "# The same")
        laptop.write("Draft.md", "# Shared")
        connect(laptop)
        desktop.write(".gitignore", "Diary.md\nDraft.md\n")
        desktop.write("Diary.md", "# The same")
        desktop.write("Draft.md", "# Private")
        val before = desktop.notes()

        val afterFiles = failing(::connectStoppedAtIndex)
        val afterBranch = failing(::connectStoppedAtTheEnd)

        assertEquals(List(2) { listOf(true, before, false) }, listOf(afterFiles, afterBranch))
    }

    @Test
    fun `what a pull killed half way had taken out goes back, and what a link leads to is not touched`() {
        if ("posix" !in FileSystems.getDefault().supportedFileAttributeViews()) return
        laptop.write("Home.md", "# Home")
        bothConnected()
        root.write("Outside/Letter.md", "# Not of the vault")
        desktop.write(".git/notekea-moving/taken/Trips/Lima.md", "# Lima, saved in Obsidian")
        desktop.write(".git/notekea-moving/taken/Home.md", "# Home, saved in Obsidian")
        Files.createSymbolicLink(
            File(desktop, ".git/notekea-moving/taken/Linked").toPath(),
            File(root, "Outside").toPath()
        )

        sync(desktop)

        assertEquals(
            listOf("# Home", "# Home, saved in Obsidian", "# Lima, saved in Obsidian", "# Not of the vault", false),
            listOf(
                desktop.read("Home.md"),
                desktop.read("Home (conflict).md"),
                desktop.read("Trips/Lima.md"),
                root.read("Outside/Letter.md"),
                File(desktop, ".git/notekea-moving").exists()
            )
        )
    }

    private fun failing(connect: () -> Outcome<Unit, SyncError>): List<Any> {
        val isStopped = connect() is Outcome.Failure
        val isKeptOut = "conflict" in File(desktop, ".git/info/exclude").readText()
        return listOf(isStopped, desktop.notes(), isKeptOut)
    }

    private fun connectStoppedAtIndex(): Outcome<Unit, SyncError> {
        val stopping = Repository.getGlobalListenerList().addIndexChangedListener {
            check(desktop.read("Draft.md") != "# Shared") { "The disk failed" }
        }

        return connect(desktop).also { stopping.remove() }
    }

    private fun connectStoppedAtTheEnd(): Outcome<Unit, SyncError> = runBlocking {
        git.connect(desktop.path, url, null) { error("The settings could not be saved") }
    }

    // The pull has read the vault and has written none of it.
    private fun onceMoving(action: () -> Unit): ListenerHandle {
        var isDone = false

        return Repository.getGlobalListenerList().addRefsChangedListener {
            val isMoving = it.repository.exactRef("refs/notekea/moving") != null
            if (!isMoving || isDone) return@addRefsChangedListener
            isDone = true
            action()
        }
    }

    private fun texts(): Collection<String> = desktop.notes().values

    private fun bothConnected() = listOf(laptop, desktop).forEach { connect(it) }

    private fun connect(vault: File): Outcome<Unit, SyncError> = runBlocking { git.connect(vault.path, url, null) }

    private fun sync(vault: File): SyncError? = runBlocking { SyncCycle.run(git, vault.path, null) }

    private fun File.notes(): Map<String, String> = walkTopDown()
        .onEnter { it == this || !it.name.startsWith(".") }
        .filter { it.isFile && it.name != ".gitignore" }
        .associate { it.relativeTo(this).invariantSeparatorsPath to it.readText() }
}
