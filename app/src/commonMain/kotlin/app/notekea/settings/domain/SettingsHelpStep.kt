package app.notekea.settings.domain

sealed interface SettingsHelpStep {
    data class Reply(val text: String) : SettingsHelpStep

    data class Failed(val error: SettingsHelpError) : SettingsHelpStep
}
