package app.notekea.feature.settings.presentation.help

import app.notekea.core.settings.domain.SettingsPlace
import app.notekea.core.settings.domain.SettingsTopic

sealed interface SettingsHelpIntent {
    data class OnDraftChange(val text: String) : SettingsHelpIntent

    data class OnAsk(val topic: SettingsTopic) : SettingsHelpIntent

    data object OnStop : SettingsHelpIntent

    data class OnShow(val place: SettingsPlace) : SettingsHelpIntent

    data object OnClose : SettingsHelpIntent
}
