package app.notekea.feature.suggestions.domain

import app.notekea.core.common.time.CalendarDate

data class SuggestionMarks(
    val dismissed: Set<String> = emptySet(),
    val snoozed: Map<String, CalendarDate> = emptyMap()
) {
    fun pruned(today: CalendarDate): SuggestionMarks = copy(
        snoozed = snoozed.filterValues { it > today },
        dismissed = dismissed
            .filterNot { id ->
                Suggestion.DateComing.dateOf(id)?.let { it < today } ?: false
            }.toSet()
    )

    fun shows(suggestion: Suggestion, today: CalendarDate): Boolean {
        val until = snoozed[suggestion.id]
        return suggestion.id !in dismissed && (until == null || today >= until)
    }
}
