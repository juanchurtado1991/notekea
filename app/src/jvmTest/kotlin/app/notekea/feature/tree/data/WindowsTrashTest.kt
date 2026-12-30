package app.notekea.feature.tree.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.JvmSystemTrash
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.data.RecycleBinContent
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

    private var bin = RecycleBinContent(7, 5_000)

    @AfterTest
    fun tearDown() {
        vault.deleteRecursively()
    }

    @Test
    fun `an entry the bin took is in the system's trash, and nothing is left of it in the vault`() {
        val location = trash(NOTE) {
            recycle(it.length())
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
    fun `a folder the bin took counts as one entry with the bytes of all its files`() {
        vault.resolve("Recipes/Soups").mkdirs()
        vault.resolve("Recipes/Soups/Ajiaco.md").writeText(TEXT)
        vault.resolve("Recipes/Open.md").writeText(NEWER)

        val location = trash("Recipes") {
            recycle((TEXT + NEWER).length.toLong())
            it.deleteRecursively()
        }

        assertEquals(TrashLocation.SYSTEM_TRASH to mapOf(NOTE to TEXT), location to texts())
    }

    @Test
    fun `a note erased while another program recycles something else stays in the vault's trash`() {
        val location = trash(NOTE) {
            recycle(it.length() + 1)
            it.deleteRecursively()
        }

        assertEquals(TrashLocation.VAULT_TRASH_FOLDER to mapOf(".trash/$NOTE" to TEXT), location to texts())
    }

    @Test
    fun `a note the bin took while another program recycles is in both, never in none`() {
        val location = trash(NOTE) {
            recycle(it.length())
            recycle(300)
            it.deleteRecursively()
        }

        assertEquals(TrashLocation.VAULT_TRASH_FOLDER to mapOf(".trash/$NOTE" to TEXT), location to texts())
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
    fun `a folder with a link inside leaves what the link points to alone, whatever the bin does`() {
        val outside = Files.createTempDirectory("notekea-outside")
        val linked = outside.resolve("Family.md").also { Files.writeString(it, NEWER) }
        val recipes = vault.toPath().resolve("Recipes")

        val answers = listOf<(File) -> Unit>(
            {},
            {
                recycle(TEXT.length.toLong())
                Files.delete(it.toPath().resolve("Link"))
                it.deleteRecursively()
            }
        )

        val told = answers.map { answer ->
            Files.createDirectories(recipes)
            Files.writeString(recipes.resolve("Ajiaco.md"), TEXT)
            Files.createSymbolicLink(recipes.resolve("Link"), outside)
            trash("Recipes", askWindows = answer) to Files.exists(linked)
        }

        // Not left to the end's cleaning, which follows links.
        Files.delete(vault.toPath().resolve(".trash/Recipes/Link"))
        outside.toFile().deleteRecursively()

        assertEquals(listOf(TrashLocation.VAULT_TRASH_FOLDER to true, TrashLocation.SYSTEM_TRASH to true), told)
    }

    @Test
    fun `a drive with no bin is never asked to delete`() {
        val asked = mutableListOf<File>()

        val location = trash(NOTE, contentOfBin = { null }) { asked += it }

        assertEquals(
            Triple(TrashLocation.VAULT_TRASH_FOLDER, emptyList(), mapOf(".trash/$NOTE" to TEXT)),
            Triple(location, asked.toList(), texts())
        )
    }

    @Test
    fun `the real Windows keeps in its bin what is said to be in the trash`() {
        assumeTrue(isWindows)
        vault.resolve("Empty.md").writeText("")
        vault.resolve("Recipes/Soups").mkdirs()
        vault.resolve("Recipes/Soups/Ajiaco.md").writeText(TEXT)
        vault.resolve("Recipes/Open.md").writeText(NEWER)

        val sizes = mapOf(NOTE to TEXT.length, "Empty.md" to 0, "Recipes" to TEXT.length + NEWER.length)

        // All three are asked before any is judged, so a failure shows what Windows counts for each.
        val told = sizes.map { (name, size) ->
            val before = WindowsRecycleBin.contentFor(note)
            val location = realTrash(vault, name)
            val after = WindowsRecycleBin.contentFor(note)
            val isExact = before != null && after == RecycleBinContent(before.entries + 1, before.bytes + size)

            (location == TrashLocation.SYSTEM_TRASH && isExact) to "$name, $size bytes: $location, $before -> $after"
        }

        assertTrue(told.all { it.first }, told.joinToString("\n", "\n") { it.second })
        assertEquals(emptyMap(), texts())
    }

    @Test
    fun `the real Windows never loses a note of a network drive`() {
        assumeTrue(isWindows)
        val shared = File("\\\\localhost\\" + vault.path.replaceFirst(':', '$'))
        val isShared = shared.exists()

        // A person's own Windows may not share its drive; the one that checks every change does.
        if (System.getenv("CI") == null) assumeTrue(isShared)
        assertTrue(isShared, "$shared is not shared")
        val before = checkNotNull(WindowsRecycleBin.contentFor(note))

        val location = realTrash(shared, NOTE)
        val after = checkNotNull(WindowsRecycleBin.contentFor(note))
        val isInBin = after.entries > before.entries

        val expected = if (isInBin) {
            TrashLocation.SYSTEM_TRASH to emptyMap()
        } else {
            TrashLocation.VAULT_TRASH_FOLDER to mapOf(".trash/$NOTE" to TEXT)
        }

        assertEquals(expected, location to texts(), "$before -> $after")
    }

    private fun recycle(bytes: Long) {
        bin = RecycleBinContent(bin.entries + 1, bin.bytes + bytes)
    }

    private fun texts(): Map<String, String> = vault
        .walk()
        .filter { it.isFile }
        .associate { it.relativeTo(vault).invariantSeparatorsPath to it.readText() }

    private fun realTrash(folder: File, path: String): TrashLocation? {
        val system = JvmSystemTrash(OperatingSystem.WINDOWS, ::runCommand)
        return trash(
            path,
            folder = folder,
            contentOfBin = WindowsRecycleBin::contentFor
        ) { system.moveToTrash(it.path) }
    }

    private fun trash(
        path: String,
        fileSystem: FileSystem = FileSystem.SYSTEM,
        folder: File = vault,
        contentOfBin: (File) -> RecycleBinContent? = { bin },
        askWindows: (File) -> Unit
    ): TrashLocation? {
        val dispatchers = JvmAppDispatchers()
        val locks = NoteLocks()

        val trash = WindowsTrash(
            { askWindows(File(it)) },
            VaultFolderTrash(fileSystem, dispatchers, locks),
            dispatchers,
            locks,
            contentOfBin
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
