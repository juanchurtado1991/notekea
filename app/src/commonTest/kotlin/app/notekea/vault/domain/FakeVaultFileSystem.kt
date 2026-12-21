package app.notekea.vault.domain

import app.notekea.core.domain.Outcome

/**
 * In-memory [VaultFileSystem]: folders not in [folders] are missing, those in [filled] have files (so a new vault there
 * is refused); [createFailure] makes creation fail.
 */
class FakeVaultFileSystem : VaultFileSystem {
    val folders = mutableMapOf<String, FolderAccess>()
    val filled = mutableSetOf<String>()
    val discarded = mutableListOf<String>()
    val emptied = mutableListOf<String>()
    var createFailure: VaultError? = null
    var suggestedParent = DEFAULT_PARENT

    override suspend fun access(path: String): FolderAccess = folders[path] ?: FolderAccess.MISSING

    override fun childPath(parentPath: String, name: String): String = parentPath + SEPARATOR + name

    override suspend fun createFolder(
        parentPath: String,
        name: String
    ): Outcome<String, VaultError> {
        createFailure?.let {
            return Outcome.Failure(error = it)
        }

        val path = childPath(parentPath = parentPath, name = name)

        if (path in filled) {
            return Outcome.Failure(error = VaultError.FolderAlreadyExists(path = path))
        }

        folders[path] = FolderAccess.AVAILABLE

        return Outcome.Success(value = path)
    }

    override suspend fun discardImport(path: String, keepFolder: Boolean) {
        if (keepFolder) {
            emptied += path
        } else {
            discarded += path
            folders -= path
        }
    }

    override suspend fun suggestedParentFolder(): String = suggestedParent

    companion object {
        const val DEFAULT_PARENT = "/home/ana/Documents"
        const val SEPARATOR = "/"
    }
}
