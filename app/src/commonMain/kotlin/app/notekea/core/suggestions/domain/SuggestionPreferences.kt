package app.notekea.core.suggestions.domain

import app.notekea.core.domain.time.CalendarDate

/**
 * The user's choices about suggestions and tips, the same in every vault: [learnt] tips were used or dismissed, and
 * [tip] has shown since [tipSince] (a new one at most once a day).
 */
data class SuggestionPreferences(
    val kinds: Set<SuggestionKind> = SuggestionKind.entries.toSet(),
    val showsTips: Boolean = true,
    val learnt: Set<String> = emptySet(),
    val tip: String? = null,
    val tipSince: CalendarDate? = null
)
