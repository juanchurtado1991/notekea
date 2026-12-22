package app.notekea.vault.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.vault.domain.FolderAccess
import app.notekea.vault.domain.VaultError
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

class OkioVaultFileSystemTest {
    private val testDispatcher = StandardTestDispatcher()
    private val fakeFileSystem = FakeFileSystem()

    @Test
    fun `a folder is available, missing, or not readable`() = runVaultTest {
        fakeFileSystem.createDirectories(NOTES.toPath())
        fakeFileSystem.write(FILE.toPath()) { writeUtf8(CONTENT) }

        assertEquals(
            listOf(FolderAccess.AVAILABLE, FolderAccess.MISSING, FolderAccess.MISSING),
            listOf(NOTES, FILE, MISSING).map { vaultFileSystem().access(it) }
        )

        assertEquals(
            FolderAccess.NOT_READABLE,
            vaultFileSystem(fileSystem = unlistable()).access(NOTES)
        )
    }

    @Test
    fun `a new folder is created, or reused when it exists and is empty`() = runVaultTest {
        fakeFileSystem.createDirectories(DOCUMENTS.toPath())

        val created = vaultFileSystem().createFolder(DOCUMENTS, NAME)

        val reused = vaultFileSystem().createFolder(DOCUMENTS, NAME)

        assertEquals(
            listOf(
                Outcome.Success(NEW_VAULT),
                Outcome.Success(NEW_VAULT)
            ),
            listOf(created, reused)
        )
    }

    @Test
    fun `creating fails for a folder with files, a missing parent or a disk error`() = runVaultTest {
        writeFile("$NEW_VAULT/a.md")

        assertEquals(
            Outcome.Failure(
                VaultError.FolderAlreadyExists(NEW_VAULT)
            ),
            vaultFileSystem().createFolder(DOCUMENTS, NAME)
        )

        assertEquals(
            Outcome.Failure(VaultError.FolderMissing(MISSING)),
            vaultFileSystem().createFolder(MISSING, NAME)
        )

        assertEquals(
            Outcome.Failure(
                VaultError.CreationFailed("$NOTES/$NAME")
            ),
            vaultFileSystem(fileSystem = readOnly()).createFolder(
                NOTES,
                NAME
            )
        )
    }

    @Test
    fun `new vaults are suggested in Documents, or in the home folder without one`() = runVaultTest {
        fakeFileSystem.createDirectories(HOME.toPath())

        val withoutDocuments = vaultFileSystem().suggestedParentFolder()
        fakeFileSystem.createDirectories(DOCUMENTS.toPath())

        assertEquals(
            listOf(HOME, DOCUMENTS),
            listOf(withoutDocuments, vaultFileSystem().suggestedParentFolder())
        )
    }

    private fun readOnly(): FileSystem {
        fakeFileSystem.createDirectories(NOTES.toPath())

        return object : ForwardingFileSystem(fakeFileSystem) {
            override fun createDirectory(dir: Path, mustCreate: Boolean) = throw IOException(DENIED)
        }
    }

    private fun runVaultTest(block: suspend TestScope.() -> Unit) = runTest(
        testDispatcher
    ) { block() }

    // Import a vault from a repository (2026-11-14): a failed or cancelled import leaves no folder half made, not
    // even the notes it had already brought.
    @Test
    fun `the folder a failed import was making goes with all it had brought`() = runVaultTest {
        val imported = "$DOCUMENTS/Imported"
        writeFile("$imported/.git/config")
        writeFile("$imported/Brought.md")
        writeFile("$DOCUMENTS/Mine.md")

        vaultFileSystem().discardImport(imported, false)

        assertEquals(
            listOf(false, true),
            listOf(
                fakeFileSystem.exists(imported.toPath()),
                fakeFileSystem.exists("$DOCUMENTS/Mine.md".toPath())
            )
        )
    }

    // Code review 2026-12-11: a folder that was there before the import is emptied, never removed.
    @Test
    fun `a folder that was there before the import keeps existing, emptied`() = runVaultTest {
        val imported = "$DOCUMENTS/Imported"
        writeFile("$imported/.git/config")
        writeFile("$imported/Brought.md")

        vaultFileSystem().discardImport(imported, true)

        assertEquals(
            listOf<Any?>(true, emptyList<okio.Path>()),
            listOf<Any?>(
                fakeFileSystem.metadataOrNull(imported.toPath())?.isDirectory,
                fakeFileSystem.list(imported.toPath())
            )
        )
    }

    private fun unlistable(): FileSystem {
        fakeFileSystem.createDirectories(NOTES.toPath())

        return object : ForwardingFileSystem(fakeFileSystem) {
            override fun list(dir: Path): List<Path> = throw IOException(DENIED)
        }
    }

    private fun vaultFileSystem(fileSystem: FileSystem = fakeFileSystem): OkioVaultFileSystem = OkioVaultFileSystem(
        fileSystem,
        FakeAppDispatchers(testDispatcher),
        HOME
    )

    private fun writeFile(path: String) {
        fakeFileSystem.createDirectories(path.toPath().parent!!)
        fakeFileSystem.write(path.toPath()) { writeUtf8(CONTENT) }
    }

    companion object {
        private const val CONTENT = "# Note"
        private const val DENIED = "Permission denied"
        private const val HOME = "/home/ana"
        private const val DOCUMENTS = "$HOME/Documents"
        private const val FILE = "$HOME/notes.txt"
        private const val MISSING = "$HOME/Missing"
        private const val NAME = "My Notes"
        private const val NEW_VAULT = "$DOCUMENTS/$NAME"
        private const val NOTES = "$HOME/Notes"
    }
}
