package app.notekea.feature.settings.presentation.files

data class FilesSettingsState(
    val hasVault: Boolean = false,
    val attachments: String = "",
    val dailyFolder: String = "",
    val dailyFormat: String = "",
    val templatesFolder: String = "",
    val hasFailed: Boolean = false,
    val folders: List<String> = emptyList(),
    val formats: List<DateFormatChoice> = emptyList()
) {
    fun foldersWith(current: String): List<String> = (folders + current)
        .filter { it.isNotBlank() }
        .distinct()
        .sorted()
}
