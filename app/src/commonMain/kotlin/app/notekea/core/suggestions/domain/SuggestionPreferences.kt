package app.notekea.core.suggestions.domain

import app.notekea.core.domain.time.CalendarDate

/**
 * The person's choices about suggestions and tips, the same in every vault: the [kinds] looked for, whether the tips
 * show ([showsTips]), the tips [learnt] by using what they teach or dismissed, and the [tip] shown since [tipSince]
 * (a new one at most once a day).
 */
data class SuggestionPreferences(
    val kinds: Set<SuggestionKind> = SuggestionKind.entries.toSet(),
    val showsTips: Boolean = true,
    val learnt: Set<String> = emptySet(),
    val tip: String? = null,
    val tipSince: CalendarDate? = null
)
