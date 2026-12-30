package app.notekea.feature.vault.domain

interface FolderPicker {
    suspend fun pickFolder(initialPath: String?): String?
}
