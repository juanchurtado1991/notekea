package app.notekea.feature.settings.presentation.suggestions

import app.notekea.core.suggestions.domain.SuggestionKind

sealed interface SuggestionSettingsIntent {
    data class OnKindToggle(val kind: SuggestionKind) : SuggestionSettingsIntent

    data object OnTipsToggle : SuggestionSettingsIntent

    data object OnTipsAgain : SuggestionSettingsIntent
}
