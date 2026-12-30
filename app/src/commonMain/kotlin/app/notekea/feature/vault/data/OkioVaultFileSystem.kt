package app.notekea.feature.vault.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.feature.vault.domain.FolderAccess
import app.notekea.feature.vault.domain.VaultError
import app.notekea.feature.vault.domain.VaultFileSystem
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

/** A path that is a file counts as a missing folder; a folder that cannot be listed counts as unreadable. */
class OkioVaultFileSystem(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers,
    private val homeDirectory: String
) : VaultFileSystem {
    override suspend fun access(path: String): FolderAccess = withContext(dispatchers.io) { accessOf(path.toPath()) }

    override fun childPath(parentPath: String, name: String): String = (parentPath.toPath() / name).toString()

    override suspend fun createFolder(
        parentPath: String,
        name: String
    ): Outcome<String, VaultError> = withContext(dispatchers.io) {
        val folder = parentPath.toPath() / name

        when {
            accessOf(folder = parentPath.toPath()) != FolderAccess.AVAILABLE -> {
                Outcome.Failure(VaultError.FolderMissing(parentPath))
            }

            fileSystem.exists(folder) && !isEmptyFolder(folder) -> {
                Outcome.Failure(VaultError.FolderAlreadyExists(folder.toString()))
            }

            else -> {
                createDirectories(folder)
            }
        }
    }

    override suspend fun discardImport(path: String, keepFolder: Boolean) = withContext(dispatchers.io) {
        val folder = path.toPath()

        try {
            // All of it goes: notes left without their Git folder would no longer sync and would take the name.
            if (keepFolder) {
                listOrEmpty(folder = folder).forEach { brought ->
                    fileSystem.deleteRecursively(brought)
                }
            } else {
                fileSystem.deleteRecursively(folder)
            }
        } catch (_: IOException) {
            // What could not be removed stays: the next import names the folder as taken.
        }
    }

    override suspend fun suggestedParentFolder(): String = withContext(dispatchers.io) {
        val documents = homeDirectory.toPath() / DOCUMENTS_FOLDER
        if (isDirectory(documents)) documents.toString() else homeDirectory
    }

    private fun accessOf(folder: Path): FolderAccess = try {
        if (isDirectory(folder)) {
            fileSystem.list(folder)
            FolderAccess.AVAILABLE
        } else {
            FolderAccess.MISSING
        }
    } catch (_: IOException) {
        FolderAccess.NOT_READABLE
    }

    private fun createDirectories(folder: Path): Outcome<String, VaultError> = try {
        fileSystem.createDirectories(folder)
        Outcome.Success(folder.toString())
    } catch (_: IOException) {
        Outcome.Failure(VaultError.CreationFailed(folder.toString()))
    }

    private fun isDirectory(path: Path): Boolean = fileSystem.metadataOrNull(path = path)?.isDirectory == true

    private fun isEmptyFolder(folder: Path): Boolean = isDirectory(folder) && listOrEmpty(folder).isEmpty()

    private fun listOrEmpty(folder: Path): List<Path> = fileSystem
        .listOrNull(folder)
        .orEmpty()

    companion object {
        private const val DOCUMENTS_FOLDER = "Documents"
    }
}
