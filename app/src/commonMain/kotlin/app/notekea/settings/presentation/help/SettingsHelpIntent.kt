package app.notekea.settings.presentation.help

import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.core.settings.domain.SettingsTopic

sealed interface SettingsHelpIntent {
    data class OnDraftChange(val text: String) : SettingsHelpIntent

    /** The question typed is asked about the section open ([topic]); its reply is written under it. */
    data class OnAsk(val topic: SettingsTopic) : SettingsHelpIntent

    /** The reply being written stops where it is. */
    data object OnStop : SettingsHelpIntent

    /** Show, under a reply: the setting it is about is shown again. */
    data class OnShow(val place: SettingsPlace) : SettingsHelpIntent

    /** Settings closed: the reply stops and nothing is left to show when it opens again. */
    data object OnClose : SettingsHelpIntent
}
