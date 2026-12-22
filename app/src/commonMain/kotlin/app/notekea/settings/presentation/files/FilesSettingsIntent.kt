package app.notekea.settings.presentation.files

/** What a person chooses in Settings → Files; each is saved as it is chosen. */
sealed interface FilesSettingsIntent {
    /** The page shows: the vault's settings are read again, since another program may have changed them. */
    data object OnShown : FilesSettingsIntent

    data class OnAttachmentsChange(val folder: String) : FilesSettingsIntent

    data class OnDailyFolderChange(val folder: String) : FilesSettingsIntent

    data class OnDailyFormatChange(val format: String) : FilesSettingsIntent

    data class OnTemplatesFolderChange(val folder: String) : FilesSettingsIntent
}
