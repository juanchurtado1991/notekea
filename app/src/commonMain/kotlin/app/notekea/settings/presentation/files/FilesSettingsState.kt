package app.notekea.settings.presentation.files

/**
 * Settings → Files for the open vault ([hasVault]): where attachments, daily notes and templates go ("" is the vault's
 * top folder), chosen among [folders] and [formats], and whether the last save failed ([hasFailed]).
 */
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
    /** The folders a setting can be given: the vault's, plus [current] when it is not one yet. */
    fun foldersWith(current: String): List<String> = (folders + current)
        .filter { it.isNotBlank() }
        .distinct()
        .sorted()
}
