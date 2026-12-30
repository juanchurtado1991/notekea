package app.notekea.feature.settings.domain

sealed interface SettingsHelpError {
    data object NoModel : SettingsHelpError

    data object NotEnoughMemory : SettingsHelpError

    data object ModelTooLarge : SettingsHelpError

    data object ModelFailed : SettingsHelpError
}
