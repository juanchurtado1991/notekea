package app.notekea.vault.domain

interface FolderPicker {
    suspend fun pickFolder(initialPath: String?): String?
}
