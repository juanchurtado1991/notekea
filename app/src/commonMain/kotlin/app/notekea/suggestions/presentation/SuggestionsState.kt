package app.notekea.suggestions.presentation

import app.notekea.suggestions.domain.ModelLook
import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.Tip

/**
 * The Suggestions tab: what was found ([suggestions]), the [tip] of the day and how many tips are [learnt], whether
 * tips show, and the look with the model the person asks for ([modelLook]); the rail counts the [suggestions].
 */
data class SuggestionsState(
    val suggestions: List<Suggestion> = emptyList(),
    val tip: Tip? = null,
    val learnt: Int = 0,
    val showsTips: Boolean = true,
    val isLoading: Boolean = true,
    val modelLook: ModelLook = ModelLook.READY,
    val hasModelQuestions: Boolean = false
)
