package app.notekea.core.suggestions.domain

import app.notekea.core.domain.time.CalendarDate

data class SuggestionPreferences(
    val kinds: Set<SuggestionKind> = SuggestionKind.entries.toSet(),
    val showsTips: Boolean = true,
    val learnt: Set<String> = emptySet(),
    val tip: String? = null,
    val tipSince: CalendarDate? = null
)
