package app.notekea.feature.sync.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.AppRemovals
import app.notekea.feature.sync.domain.GoneChoice
import app.notekea.feature.sync.domain.SyncError
import java.io.File
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import okio.FileSystem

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
        AppRemovals(FileSystem.SYSTEM).add(laptop.path, RelativePath("Old"))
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
        AppRemovals(FileSystem.SYSTEM).add(laptop.path, RelativePath("Old"))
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

    private fun connected(vararg notes: String) {
        notes.forEach { laptop.write(it, it) }
        runBlocking { git.connect(laptop.path, url, null) }
    }

    private fun answer(choice: GoneChoice) = runBlocking { git.settleGone(laptop.path, LOST_NOTES, choice) }

    private fun pending(): Int = runBlocking { git.pendingChanges(laptop.path) }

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
