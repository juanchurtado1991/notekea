package app.notekea.vault.domain

import app.notekea.core.domain.Outcome

interface VaultFileSystem {
    suspend fun access(path: String): FolderAccess

    /** The path [createFolder] gives `parentPath/name`, without touching the disk. */
    fun childPath(parentPath: String, name: String): String

    /** Creates `parentPath/name`, or reuses it when it exists and is empty, and returns its path. */
    suspend fun createFolder(parentPath: String, name: String): Outcome<String, VaultError>

    /**
     * Takes away what a failed or cancelled import brought into [path]; with [keepFolder] (it existed before) only its
     * contents go.
     */
    suspend fun discardImport(path: String, keepFolder: Boolean)

    /** Where new vaults are suggested: the user's Documents folder, or the home folder when there is none. */
    suspend fun suggestedParentFolder(): String
}
