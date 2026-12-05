package app.notekea.settings.presentation.suggestions

import app.notekea.core.suggestions.domain.SuggestionKind

/** Settings → Suggestions: a kind turned on or off, the tips shown or hidden, or shown again from the first. */
sealed interface SuggestionSettingsIntent {
    data class OnKindToggle(val kind: SuggestionKind) : SuggestionSettingsIntent

    data object OnTipsToggle : SuggestionSettingsIntent

    data object OnTipsAgain : SuggestionSettingsIntent
}
