package app.notekea.feature.vault.domain

import app.notekea.core.common.Outcome

class FakeVaultFileSystem : VaultFileSystem {
    val folders = mutableMapOf<String, FolderAccess>()
    val filled = mutableSetOf<String>()
    val discarded = mutableListOf<String>()
    val emptied = mutableListOf<String>()
    var createFailure: VaultError? = null
    var suggestedParent = DEFAULT_PARENT

    override suspend fun access(path: String): FolderAccess = folders[path] ?: FolderAccess.MISSING

    override fun childPath(parentPath: String, name: String): String = parentPath + SEPARATOR + name

    override suspend fun createFolder(parentPath: String, name: String): Outcome<String, VaultError> {
        createFailure?.let {
            return Outcome.Failure(it)
        }

        val path = childPath(parentPath, name)

        if (path in filled) {
            return Outcome.Failure(VaultError.FolderAlreadyExists(path))
        }

        folders[path] = FolderAccess.AVAILABLE

        return Outcome.Success(path)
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
