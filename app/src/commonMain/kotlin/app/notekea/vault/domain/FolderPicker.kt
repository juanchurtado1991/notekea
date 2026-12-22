package app.notekea.vault.domain

interface FolderPicker {
    /** Returns the chosen folder's path, or null when the user cancels. */
    suspend fun pickFolder(initialPath: String?): String?
}
