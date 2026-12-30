package app.notekea.feature.tree.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.JvmSystemTrash
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.data.WindowsRecycleBin
import app.notekea.core.notes.data.refusingMoves
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.core.platform.data.runCommand
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.feature.tree.domain.files.TrashLocation
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import org.junit.Assume.assumeTrue

/** The bin of a stand-in Windows, and at the end the real one, which only runs there. */
class WindowsTrashTest {
    private val vault = Files.createTempDirectory("notekea-bin").toFile()
    private val note = vault.resolve(NOTE).apply { writeText(TEXT) }
    private val isWindows = System.getProperty("os.name").startsWith("Windows")

    private var entries = 7L

    @AfterTest
    fun tearDown() {
        vault.deleteRecursively()
    }

    @Test
    fun `an entry the bin took is in the system's trash, and nothing is left of it in the vault`() {
        val location = trash(NOTE) {
            entries++
            it.deleteRecursively()
        }

        assertEquals(TrashLocation.SYSTEM_TRASH to emptyMap(), location to texts())
    }

    @Test
    fun `a note Windows erases, saying it worked, is told in the vault's trash and is there, with its date`() {
        note.setLastModified(WRITTEN)

        val location = trash(NOTE) { it.deleteRecursively() }

        assertEquals(
            Triple(TrashLocation.VAULT_TRASH_FOLDER, mapOf(".trash/$NOTE" to TEXT), WRITTEN),
            Triple(location, texts(), vault.resolve(".trash/$NOTE").lastModified())
        )
    }

    @Test
    fun `the copy is whole in the vault's trash before Windows is asked, so a stop at any point leaves it there`() {
        val whenAsked = mutableListOf<Map<String, String>>()

        trash(NOTE) { whenAsked += texts() }

        assertEquals(listOf(mapOf(NOTE to TEXT, ".trash/$NOTE" to TEXT)), whenAsked.toList())
    }

    @Test
    fun `a note Windows leaves where it was goes to the vault's trash, once`() {
        val location = trash(NOTE) {}

        assertEquals(TrashLocation.VAULT_TRASH_FOLDER to mapOf(".trash/$NOTE" to TEXT), location to texts())
    }

    @Test
    fun `a note that cannot be trashed at all stays where it was, and leaves no copy`() {
        val location = trash(NOTE, FileSystem.SYSTEM.refusingMoves()) {}

        assertEquals(null to mapOf(NOTE to TEXT), location to texts())
    }

    @Test
    fun `a folder erased in part is whole in the vault's trash, and what was left goes beside it as it is now`() {
        vault.resolve("Recipes/Soups").mkdirs()
        vault.resolve("Recipes/Soups/Ajiaco.md").writeText(TEXT)
        vault.resolve("Recipes/Open.md").writeText(TEXT)

        val location = trash("Recipes") {
            it.resolve("Soups").deleteRecursively()
            it.resolve("Open.md").writeText(NEWER)
        }

        assertEquals(
            TrashLocation.VAULT_TRASH_FOLDER to mapOf(
                NOTE to TEXT,
                ".trash/Recipes/Soups/Ajiaco.md" to TEXT,
                ".trash/Recipes/Open.md" to TEXT,
                ".trash/Recipes 2/Open.md" to NEWER
            ),
            location to texts()
        )
    }

    @Test
    fun `a drive with no bin is never asked to delete`() {
        val asked = mutableListOf<File>()

        val location = trash(NOTE, entriesInBin = { null }) { asked += it }

        assertEquals(
            Triple(TrashLocation.VAULT_TRASH_FOLDER, emptyList(), mapOf(".trash/$NOTE" to TEXT)),
            Triple(location, asked.toList(), texts())
        )
    }

    @Test
    fun `the real Windows keeps in its bin what is said to be in the trash`() {
        assumeTrue(isWindows)
        val before = WindowsRecycleBin.entriesFor(note)

        val location = realTrash(vault)

        assertEquals(
            Triple(TrashLocation.SYSTEM_TRASH, emptyMap(), before?.plus(1)),
            Triple(location, texts(), WindowsRecycleBin.entriesFor(note))
        )
    }

    @Test
    fun `the real Windows never loses a note of a network drive`() {
        assumeTrue(isWindows)
        val shared = File("\\\\localhost\\" + vault.path.replaceFirst(':', '$'))
        val isShared = shared.exists()

        // A person's own Windows may not share its drive; the one that checks every change does.
        if (System.getenv("CI") == null) assumeTrue(isShared)
        assertTrue(isShared, "$shared is not shared")
        val before = WindowsRecycleBin.entriesFor(note)

        val location = realTrash(shared)
        val isInBin = before != null && (WindowsRecycleBin.entriesFor(note) ?: before) > before

        val expected = if (isInBin) {
            TrashLocation.SYSTEM_TRASH to emptyMap()
        } else {
            TrashLocation.VAULT_TRASH_FOLDER to mapOf(".trash/$NOTE" to TEXT)
        }

        assertEquals(expected, location to texts())
    }

    private fun texts(): Map<String, String> = vault
        .walk()
        .filter { it.isFile }
        .associate { it.relativeTo(vault).invariantSeparatorsPath to it.readText() }

    private fun realTrash(folder: File): TrashLocation? {
        val system = JvmSystemTrash(OperatingSystem.WINDOWS, ::runCommand)
        return trash(
            NOTE,
            folder = folder,
            entriesInBin = WindowsRecycleBin::entriesFor
        ) { system.moveToTrash(it.path) }
    }

    private fun trash(
        path: String,
        fileSystem: FileSystem = FileSystem.SYSTEM,
        folder: File = vault,
        entriesInBin: (File) -> Long? = { entries },
        askWindows: (File) -> Unit
    ): TrashLocation? {
        val dispatchers = JvmAppDispatchers()
        val locks = NoteLocks()

        val trash = WindowsTrash(
            { askWindows(File(it)) },
            VaultFolderTrash(fileSystem, dispatchers, locks),
            dispatchers,
            locks,
            entriesInBin
        )

        return when (val outcome = runBlocking { trash.moveToTrash(folder.path, RelativePath(path)) }) {
            is Outcome.Success -> outcome.value
            is Outcome.Failure -> null
        }
    }

    private companion object {
        const val NEWER = "Written meanwhile"
        const val NOTE = "Arepas.md"
        const val TEXT = "Dos tazas de harina"
        const val WRITTEN = 1_700_000_000_000L
    }
}
