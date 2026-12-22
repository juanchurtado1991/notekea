package app.notekea.vault.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.ValidateFileNameUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Clock

/** A vault brought from a Git repository, from the welcome screen. */
class ImportVaultUseCaseTest {
    private val fileSystem = FakeVaultFileSystem()
    private val recents = FakeRecentVaultsStore()
    private val importer = FakeVaultImporter()

    private val import = ImportVaultUseCase(
        fileSystem,
        ValidateFileNameUseCase(),
        importer,
        OpenVaultUseCase(
            fileSystem,
            recents,
            Clock.System
        )
    )

    private suspend fun run(
        name: String = "notes",
        url: String = " https://github.com/ana/notes.git ",
        token: String? = " "
    ) = import(
        FakeVaultFileSystem.DEFAULT_PARENT,
        name,
        url,
        token
    )

    @Test
    fun `the repository is brought into a new folder, which opens as the vault`() = runTest {
        val vault = run()
        val folder = "${FakeVaultFileSystem.DEFAULT_PARENT}/notes"

        assertEquals(
            listOf<Any?>(
                folder,
                listOf(listOf(folder, "https://github.com/ana/notes.git", null))
            ),
            listOf<Any?>(
                (vault as Outcome.Success).value.path,
                importer.imported
            )
        )
    }

    @Test
    fun `a repository that cannot be brought leaves no folder behind, and says why`() = runTest {
        importer.failure = VaultError.RepositoryRefused
        val folder = "${FakeVaultFileSystem.DEFAULT_PARENT}/notes"

        assertEquals(
            listOf<Any?>(
                Outcome.Failure(VaultError.RepositoryRefused),
                listOf(folder)
            ),
            listOf<Any?>(run(), fileSystem.discarded)
        )
    }

    // Code review 2026-12-11: an empty folder the person already had was removed when the import failed.
    @Test
    fun `a failed import into a folder that was already there empties it and never removes it`() = runTest {
        importer.failure = VaultError.RepositoryRefused
        val folder = "${FakeVaultFileSystem.DEFAULT_PARENT}/notes"
        fileSystem.folders[folder] = FolderAccess.AVAILABLE

        run()

        assertEquals(
            listOf<Any?>(
                listOf(folder),
                emptyList<String>(),
                FolderAccess.AVAILABLE
            ),
            listOf<Any?>(
                fileSystem.emptied,
                fileSystem.discarded,
                fileSystem.access(folder)
            )
        )
    }

    // Code review 2026-12-11: only a cancellation took the half-made folder away; any other throw left it.
    @Test
    fun `an importer that throws leaves no folder behind`() = runTest {
        importer.crash = IllegalStateException("broken")
        val folder = "${FakeVaultFileSystem.DEFAULT_PARENT}/notes"

        val thrown = assertFailsWith<IllegalStateException> { run() }

        assertEquals(
            listOf<Any?>("broken", listOf(folder)),
            listOf<Any?>(thrown.message, fileSystem.discarded)
        )
    }

    @Test
    fun `a folder that holds files is never imported into, and no address is asked of Git`() = runTest {
        val folder = "${FakeVaultFileSystem.DEFAULT_PARENT}/notes"
        fileSystem.filled += folder

        val taken = run()
        val unnamed = run("a/b")
        val noAddress = run(url = "  ")
        val notOne = run(url = "github.com/ana/notes")

        assertEquals(
            listOf<Any?>(
                Outcome.Failure(VaultError.FolderAlreadyExists(folder)),
                Outcome.Failure(VaultError.InvalidName),
                Outcome.Failure(VaultError.RepositoryBadAddress),
                emptyList<Any>()
            ),
            listOf<Any?>(taken, unnamed, noAddress, importer.imported)
        )
    }

    @Test
    fun `the folder is suggested after the repository's name`() {
        assertEquals(
            listOf("notes", "notes", "vault"),
            listOf(
                ImportVaultUseCase.nameOf("https://github.com/ana/notes.git"),
                ImportVaultUseCase.nameOf("https://github.com/ana/notes/"),
                ImportVaultUseCase.nameOf("file:/home/ana/vault")
            )
        )
    }
}
