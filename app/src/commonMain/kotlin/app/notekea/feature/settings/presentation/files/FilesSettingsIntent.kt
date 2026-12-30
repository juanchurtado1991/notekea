package app.notekea.feature.settings.presentation.files

sealed interface FilesSettingsIntent {
    data object OnShown : FilesSettingsIntent

    data class OnAttachmentsChange(val folder: String) : FilesSettingsIntent

    data class OnDailyFolderChange(val folder: String) : FilesSettingsIntent

    data class OnDailyFormatChange(val format: String) : FilesSettingsIntent

    data class OnTemplatesFolderChange(val folder: String) : FilesSettingsIntent
}
