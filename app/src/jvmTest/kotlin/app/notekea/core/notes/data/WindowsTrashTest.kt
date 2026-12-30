package app.notekea.core.notes.data

import app.notekea.core.platform.data.runCommand
import app.notekea.core.platform.domain.OperatingSystem
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Assume.assumeTrue

/** The bin of a stand-in Windows, and at the end the real one, which only runs there. */
class WindowsTrashTest {
    private val folder = Files.createTempDirectory("notekea-bin").toFile()
    private val note = folder.resolve("Arepas.md").apply { writeText(TEXT) }

    private var entries = 7L

    @AfterTest
    fun tearDown() {
        folder.deleteRecursively()
    }

    @Test
    fun `an entry the bin took is in the trash, and nothing is left of it`() {
        val isMoved = trash {
            entries++
            it.deleteRecursively()
        }.moveToTrash(note.path)

        assertEquals(true to emptyList(), isMoved to left())
    }

    @Test
    fun `a note Windows deletes for good, saying it worked, is still there`() {
        val isMoved = trash { it.deleteRecursively() }.moveToTrash(note.path)

        assertEquals(Triple(false, listOf(note.name), TEXT), Triple(isMoved, left(), note.readText()))
    }

    @Test
    fun `a folder deleted for good in part has all its notes, those left as they are now`() {
        val recipes = folder.resolve("Recipes")
        recipes.resolve("Soups").mkdirs()
        val gone = recipes.resolve("Soups/Ajiaco.md").apply { writeText(TEXT) }
        val open = recipes.resolve("Open.md").apply { writeText(TEXT) }

        val isMoved = trash {
            gone.parentFile.deleteRecursively()
            open.writeText("Written meanwhile")
            false
        }.moveToTrash(recipes.path)

        assertEquals(
            listOf<Any>(false, TEXT, "Written meanwhile", listOf(note.name, recipes.name)),
            listOf(isMoved, gone.readText(), open.readText(), left())
        )
    }

    @Test
    fun `the spare stays when what was deleted cannot be put back`() {
        val recipes = folder.resolve("Recipes").apply { mkdirs() }
        recipes.resolve("Ajiaco.md").writeText(TEXT)

        val isMoved = trash {
            it.deleteRecursively()
            it.writeText("A file took the folder's name")
            true
        }.moveToTrash(recipes.path)

        val kept = folder
            .walk()
            .filter { it.name == "Ajiaco.md" }
            .map { it.readText() }
            .toList()
        assertEquals(false to listOf(TEXT), isMoved to kept)
    }

    @Test
    fun `a drive with no bin is never asked to delete`() {
        val asked = mutableListOf<File>()

        val isMoved = JvmSystemTrash(OperatingSystem.WINDOWS, ::runCommand, { asked.add(it) }, { null })
            .moveToTrash(note.path)

        assertEquals(Triple(false, emptyList(), TEXT), Triple(isMoved, asked.toList(), note.readText()))
    }

    @Test
    fun `the real Windows keeps in its bin what is said to be in the trash`() {
        assumeTrue(System.getProperty("os.name").startsWith("Windows"))
        val before = WindowsRecycleBin.entriesFor(note)

        val isMoved = JvmSystemTrash(OperatingSystem.WINDOWS, ::runCommand).moveToTrash(note.path)

        assertEquals(
            listOf<Any?>(true, emptyList<String>(), before?.plus(1)),
            listOf(isMoved, left(), WindowsRecycleBin.entriesFor(note))
        )
    }

    @Test
    fun `the real Windows never loses a note of a network drive`() {
        assumeTrue(System.getProperty("os.name").startsWith("Windows"))
        val shared = File("\\\\localhost\\" + note.path.replaceFirst(':', '$'))
        assumeTrue(shared.exists())
        val before = WindowsRecycleBin.entriesFor(note)

        val isMoved = JvmSystemTrash(OperatingSystem.WINDOWS, ::runCommand).moveToTrash(shared.path)
        val isInBin = before != null && (WindowsRecycleBin.entriesFor(note) ?: before) > before

        assertEquals(listOf(isMoved, !isMoved), listOf(isInBin, note.exists()))
    }

    private fun left(): List<String> = folder.list().orEmpty().sorted()

    private fun trash(askDesktop: (File) -> Boolean) =
        JvmSystemTrash(OperatingSystem.WINDOWS, ::runCommand, askDesktop, { entries })

    private companion object {
        const val TEXT = "Dos tazas de harina"
    }
}
