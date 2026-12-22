package app.notekea.tree.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.tree.domain.TrashLocation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals

class VaultFolderTrashTest {
    private val testDispatcher = StandardTestDispatcher()
    private val fakeFileSystem = FakeFileSystem()

    @Test
    fun `notes and folders move into the vault trash folder with their content`() = runTrashTest {
        writeNote("Recipes/Arepas.md")
        writeNote("Travel/Lisbon trip.md")

        val outcomes = listOf(
            "Recipes/Arepas.md",
            "Travel"
        ).map { trash().moveToTrash(VAULT, path(it)) }

        assertEquals(
            List(2) { Outcome.Success(TrashLocation.VAULT_TRASH_FOLDER) },
            outcomes
        )

        assertEquals(
            listOf(false, false, CONTENT, CONTENT),
            listOf(
                fakeFileSystem.exists(vaultPath("Recipes/Arepas.md")),
                fakeFileSystem.exists(vaultPath("Travel")),
                fakeFileSystem.read(vaultPath(".trash/Arepas.md")) { readUtf8() },
                fakeFileSystem
                    .read(vaultPath(".trash/Travel/Lisbon trip.md")) { readUtf8() }
            )
        )
    }

    @Test
    fun `a name already in the trash gets the next free number`() = runTrashTest {
        listOf(
            ".trash/Arepas.md",
            ".trash/Arepas 2.md",
            "Arepas.md",
            "Recipes/Arepas.md"
        ).forEach { writeNote(it) }

        listOf("Arepas.md", "Recipes/Arepas.md").forEach {
            trash().moveToTrash(VAULT, path(it))
        }

        assertEquals(
            listOf("Arepas 2.md", "Arepas 3.md", "Arepas 4.md", "Arepas.md"),
            fakeFileSystem
                .list(dir = vaultPath(".trash"))
                .map { it.name }
                .sorted()
        )
    }

    @Test
    fun `a missing entry or a refusing disk fails`() = runTrashTest {
        writeNote("Arepas.md")

        assertEquals(
            listOf(
                Outcome.Failure(NotesError.EntryMissing("Gone.md")),
                Outcome.Failure(NotesError.OperationFailed("Arepas.md"))
            ),
            listOf(
                trash().moveToTrash(VAULT, path("Gone.md")),
                trash(fileSystem = refusing()).moveToTrash(
                    VAULT,
                    path("Arepas.md")
                )
            )
        )
    }

    private fun path(value: String): RelativePath = RelativePath(value)

    private fun refusing(): FileSystem = object : ForwardingFileSystem(fakeFileSystem) {
        override fun atomicMove(source: Path, target: Path) = throw IOException(DENIED)
    }

    private fun runTrashTest(block: suspend TestScope.() -> Unit) = runTest(
        testDispatcher
    ) { block() }

    private fun trash(fileSystem: FileSystem = fakeFileSystem): VaultFolderTrash = VaultFolderTrash(
        fileSystem,
        FakeAppDispatchers(testDispatcher)
    )

    private fun vaultPath(path: String): Path = VAULT.toPath() / path

    private fun writeNote(path: String) {
        val file = vaultPath(path)
        file.parent?.let { fakeFileSystem.createDirectories(it) }
        fakeFileSystem.write(file) { writeUtf8(CONTENT) }
    }

    companion object {
        private const val CONTENT = "# Note\n"
        private const val DENIED = "Read-only file system"
        private const val VAULT = "/home/ana/Notes"
    }
}
