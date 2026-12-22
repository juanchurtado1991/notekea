package app.notekea.settings.domain

sealed interface SettingsHelpStep {
    /** The reply so far, as the model writes it. */
    data class Writing(val text: String) : SettingsHelpStep

    data class Done(val text: String) : SettingsHelpStep

    data class Failed(val error: SettingsHelpError) : SettingsHelpStep
}
