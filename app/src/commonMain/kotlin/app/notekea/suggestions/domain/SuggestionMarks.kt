package app.notekea.suggestions.domain

import app.notekea.core.domain.time.CalendarDate

/**
 * What the person did with a vault's suggestions, by their ids: [dismissed] for good ("Don't suggest this again"),
 * [snoozed] until a day ("Not now"), and [seen] in the tab, so the rail's dot shows only something new.
 */
data class SuggestionMarks(
    val dismissed: Set<String> = emptySet(),
    val snoozed: Map<String, CalendarDate> = emptyMap(),
    val seen: Set<String> = emptySet()
) {
    /** These marks on [today]: a week's wait that ended, and a date that passed, need keeping no more. */
    fun pruned(today: CalendarDate): SuggestionMarks = copy(
        snoozed = snoozed.filterValues { it > today },
        dismissed = dismissed.filterNot { id ->
            Suggestion.DateComing.dateOf(id = id)?.let { it < today } ?: false
        }.toSet()
    )

    /** Whether [suggestion] is shown on [today]. */
    fun shows(suggestion: Suggestion, today: CalendarDate): Boolean {
        val until = snoozed[suggestion.id]
        return suggestion.id !in dismissed && (until == null || today >= until)
    }
}
