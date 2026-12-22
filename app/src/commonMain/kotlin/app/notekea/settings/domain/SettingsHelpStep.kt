package app.notekea.settings.domain

sealed interface SettingsHelpStep {
    /** The reply so far, or whole in the last one. */
    data class Reply(val text: String) : SettingsHelpStep

    data class Failed(val error: SettingsHelpError) : SettingsHelpStep
}
