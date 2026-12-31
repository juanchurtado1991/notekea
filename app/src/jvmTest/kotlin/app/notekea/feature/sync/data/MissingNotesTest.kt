package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.sync.domain.GoneChoice
import app.notekea.feature.sync.domain.SyncError
import java.io.File
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking

class MissingNotesTest : TwoComputers("notekea-missing") {
    @Test
    fun `a folder that cannot be read stops the sync, named, and its notes stay on the other devices`() {
        if ("posix" !in FileSystems.getDefault().supportedFileAttributeViews()) return
        connected("Trips/2025/Lima.md", "Trips/2025/Rome.md", "Home.md")
        val folder = File(laptop, "Trips/2025").toPath()

        val outcomes = listOf("---------", "r--r--r--").map {
            Files.setPosixFilePermissions(folder, PosixFilePermissions.fromString(it))
            sync()
        }

        Files.setPosixFilePermissions(folder, PosixFilePermissions.fromString("rwxr-xr-x"))
        val stopped = Outcome.Failure(SyncError.FolderUnreadable(RelativePath("Trips/2025")))

        assertEquals(
            listOf(stopped, stopped) to setOf("Trips/2025/Lima.md", "Trips/2025/Rome.md", "Home.md"),
            outcomes to shared()
        )
    }

    @Test
    fun `the notes of a folder that cannot be read are not counted as changes`() {
        if ("posix" !in FileSystems.getDefault().supportedFileAttributeViews()) return
        connected("Trips/Lima.md", "Home.md")
        val folder = File(laptop, "Trips").toPath()
        Files.setPosixFilePermissions(folder, PosixFilePermissions.fromString("---------"))

        val counted = runBlocking { git.pendingChanges(laptop.path) }

        Files.setPosixFilePermissions(folder, PosixFilePermissions.fromString("rwxr-xr-x"))
        assertEquals(Outcome.Failure(SyncError.FolderUnreadable(RelativePath("Trips"))), counted)
    }

    @Test
    fun `several notes gone without the app are asked about, and brought back as they were`() {
        connected("Trips/Lima.md", "Trips/Rome.md", "Home.md")
        File(laptop, "Trips").deleteRecursively()

        val asked = sync()
        val answered = answer(GoneChoice.BRING_BACK)
        val after = sync()

        assertEquals(
            listOf<Any?>(LOST, DONE, DONE, "Trips/Lima.md", setOf("Trips/Lima.md", "Trips/Rome.md", "Home.md"), 0),
            listOf(asked, answered, after, laptop.read("Trips/Lima.md"), shared(), pending())
        )
    }

    @Test
    fun `notes brought back only in part are not deleted elsewhere, and the rest comes back later`() {
        if ("posix" !in FileSystems.getDefault().supportedFileAttributeViews()) return
        connected("Trips/Lima.md", "Zoo/Lion.md", "Home.md")
        File(laptop, "Trips").deleteRecursively()
        File(laptop, "Zoo/Lion.md").delete()
        val zoo = File(laptop, "Zoo").toPath()
        Files.setPosixFilePermissions(zoo, PosixFilePermissions.fromString("r-xr-xr-x"))

        val answered = answer(GoneChoice.BRING_BACK)
        val returned = laptop.read("Trips/Lima.md") to laptop.read("Zoo/Lion.md")
        Files.setPosixFilePermissions(zoo, PosixFilePermissions.fromString("rwxr-xr-x"))
        sync()

        assertEquals(
            listOf<Any?>(true, "Trips/Lima.md" to null, setOf("Trips/Lima.md", "Zoo/Lion.md", "Home.md")),
            listOf(answered is Outcome.Failure, returned, shared())
        )
    }

    @Test
    fun `notes the person says to delete leave every device`() {
        connected("Trips/Lima.md", "Trips/Rome.md", "Home.md")
        File(laptop, "Trips").deleteRecursively()
        val asked = sync()
        val answered = answer(GoneChoice.DELETE)
        sync()
        val after = shared()

        assertEquals(listOf<Any?>(LOST, DONE, setOf("Home.md")), listOf(asked, answered, after))
    }

    @Test
    fun `bringing notes back writes over nothing that is there by then`() {
        connected("Trips/Lima.md", "Trips/Rome.md")
        File(laptop, "Trips").deleteRecursively()
        sync()
        laptop.write("Trips/Lima.md", "Written again.")

        answer(GoneChoice.BRING_BACK)

        assertEquals("Written again." to "Trips/Rome.md", laptop.read("Trips/Lima.md") to laptop.read("Trips/Rome.md"))
    }

    @Test
    fun `one note deleted, several the app took away and several moved by hand are not asked about`() {
        connected("One.md", "Old/A.md", "Old/B.md", "Here/C.md", "Here/D.md")
        File(laptop, "One.md").delete()
        val one = sync()

        File(laptop, "Old").deleteRecursively()
        removedByTheApp("Old")
        val byTheApp = sync()

        File(laptop, "Here").renameTo(File(laptop, "There"))
        val moved = sync()

        assertEquals(
            listOf<Any?>(DONE, DONE, DONE, setOf("There/C.md", "There/D.md")),
            listOf(one, byTheApp, moved, shared())
        )
    }

    @Test
    fun `what the app took away counts once, not for a later loss`() {
        connected("Old/A.md", "Old/B.md", "Home.md")
        File(laptop, "Old").deleteRecursively()
        removedByTheApp("Old")
        sync()
        listOf("Old/A.md", "Old/B.md").forEach { laptop.write(it, it) }
        sync()
        File(laptop, "Old").deleteRecursively()

        val lost = listOf("Old/A.md", "Old/B.md").map(::RelativePath)
        assertEquals(Outcome.Failure(SyncError.NotesGone(lost)), sync())
    }

    @Test
    fun `a note iCloud took to its servers is not deleted elsewhere, and its mark is not synced`() {
        connected("Trips/Lima.md", "Trips/Rome.md")

        listOf("Lima.md", "Rome.md").forEach {
            File(laptop, "Trips/$it").delete()
            laptop.write("Trips/.$it.icloud", "bplist")
        }

        assertEquals(DONE to setOf("Trips/Lima.md", "Trips/Rome.md"), sync() to shared())
    }

    @Test
    fun `notes that no commit holds yet are not asked about when they go, as nothing can bring them back`() {
        connected("Home.md")
        val added = listOf("Trips/Lima.md", "Trips/Rome.md").onEach { laptop.write(it, it) }
        laptop.git("add", ".")
        added.forEach { File(laptop, it).delete() }

        assertEquals(DONE to setOf("Home.md"), sync() to shared())
    }

    @Test
    fun `settings lost with the notes are named, and brought back with them`() {
        connected("Trips/Lima.md", "Trips/Rome.md", ".obsidian/app.json", "Home.md")
        listOf("Trips", ".obsidian").forEach { File(laptop, it).deleteRecursively() }

        val asked = sync()
        val answered = answer(GoneChoice.BRING_BACK)
        val after = sync()
        val lost = listOf(".obsidian/app.json", "Trips/Lima.md", "Trips/Rome.md")

        assertEquals(
            listOf<Any?>(goneOf(lost), DONE, DONE, (lost + "Home.md").toSet()),
            listOf(asked, answered, after, shared())
        )
    }

    @Test
    fun `the settings folder lost on its own is asked about too`() {
        connected(".obsidian/app.json", ".obsidian/hotkeys.json", "Home.md")
        File(laptop, ".obsidian").deleteRecursively()

        assertEquals(goneOf(listOf(".obsidian/app.json", ".obsidian/hotkeys.json")), sync())
    }

    @Test
    fun `a note lost after the question is brought back with those it named`() {
        connected("Trips/Lima.md", "Trips/Rome.md", "Home.md", "Plan.md")
        File(laptop, "Trips").deleteRecursively()
        sync()
        File(laptop, "Home.md").delete()

        answer(GoneChoice.BRING_BACK)
        sync()

        assertEquals(setOf("Trips/Lima.md", "Trips/Rome.md", "Home.md", "Plan.md"), shared())
    }

    @Test
    fun `what the app took away and put back is asked about when it is lost later`() {
        connected("Trips/Lima.md", "Trips/Rome.md", "Home.md")
        File(laptop, "Trips").renameTo(File(laptop, "Away"))
        removedByTheApp("Trips")
        File(laptop, "Away").renameTo(File(laptop, "Trips"))
        sync()
        File(laptop, "Trips").deleteRecursively()

        assertEquals(LOST, sync())
    }

    @Test
    fun `notes iCloud took to its servers are not changes waiting to be sent`() {
        connected("Trips/Lima.md", "Trips/Rome.md")
        val before = pending()

        listOf("Lima.md", "Rome.md").forEach {
            File(laptop, "Trips/$it").delete()
            laptop.write("Trips/.$it.icloud", "bplist")
        }

        assertEquals(0 to 0, before to pending())
    }

    @Test
    fun `a vault whose own folder cannot be listed is named`() {
        if ("posix" !in FileSystems.getDefault().supportedFileAttributeViews()) return
        connected("Home.md", "Plan.md")
        Files.setPosixFilePermissions(laptop.toPath(), PosixFilePermissions.fromString("-wx--x--x"))

        val stopped = sync()

        Files.setPosixFilePermissions(laptop.toPath(), PosixFilePermissions.fromString("rwxr-xr-x"))
        assertEquals(Outcome.Failure(SyncError.FolderUnreadable(RelativePath("Laptop"))), stopped)
    }

    @Test
    fun `notes renamed only in their capitals go under one name`() {
        connected("ideas/boat.md", "ideas/car.md", "Home.md")
        File(laptop, "ideas").renameTo(File(laptop, "Ideas"))
        sync()

        assertEquals(setOf("Ideas/boat.md", "Ideas/car.md", "Home.md"), shared())
    }

    private fun goneOf(notes: List<String>) = Outcome.Failure(SyncError.NotesGone(notes.map(::RelativePath)))

    private fun removedByTheApp(path: String) = runBlocking {
        removals.recording(laptop.path, RelativePath(path)) { Outcome.Success(Unit) }
    }

    private fun connected(vararg notes: String) {
        notes.forEach { laptop.write(it, it) }
        runBlocking { git.connect(laptop.path, url, null) }
    }

    private fun answer(choice: GoneChoice) = runBlocking { git.settleGone(laptop.path, LOST_NOTES, choice) }

    private fun pending(): Int? = runBlocking { git.pendingChanges(laptop.path).valueOrNull() }

    private fun sync(): Outcome<Unit, SyncError> = runBlocking {
        val committed = git.commitAll(laptop.path, "change")
        if (committed is Outcome.Failure) return@runBlocking committed
        git.pull(laptop.path, null)
        git.push(laptop.path, null)
    }

    private fun shared(): Set<String> {
        val folder = Files.createTempDirectory(root.toPath(), "shared").toFile()
        runBlocking { git.connect(folder.path, url, null) }

        return folder
            .walkTopDown()
            .onEnter { it.name != ".git" }
            .filter { it.isFile }
            .mapTo(mutableSetOf()) { it.relativeTo(folder).invariantSeparatorsPath }
    }

    private companion object {
        val DONE = Outcome.Success(Unit)
        val LOST_NOTES = listOf(RelativePath("Trips/Lima.md"), RelativePath("Trips/Rome.md"))
        val LOST = Outcome.Failure(SyncError.NotesGone(LOST_NOTES))
    }
}
