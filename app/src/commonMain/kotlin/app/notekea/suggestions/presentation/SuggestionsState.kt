package app.notekea.suggestions.presentation

import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.Tip

/**
 * The Suggestions tab: what the code found in the notes and shows ([suggestions]), the [tip] of the day and how many
 * tips are [learnt], whether tips show ([showsTips]), and whether there is something new the tab has not shown
 * ([hasNews]), the rail's dot.
 */
data class SuggestionsState(
    val suggestions: List<Suggestion> = emptyList(),
    val tip: Tip? = null,
    val learnt: Int = 0,
    val showsTips: Boolean = true,
    val isLoading: Boolean = true,
    val hasNews: Boolean = false
)
