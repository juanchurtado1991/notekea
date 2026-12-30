package app.notekea.feature.vault.domain

import app.notekea.core.common.Outcome

interface VaultFileSystem {
    suspend fun access(path: String): FolderAccess

    fun childPath(parentPath: String, name: String): String

    suspend fun createFolder(parentPath: String, name: String): Outcome<String, VaultError>

    suspend fun discardImport(path: String, keepFolder: Boolean)

    suspend fun suggestedParentFolder(): String
}
