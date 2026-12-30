package app.notekea.feature.suggestions.presentation

import app.notekea.feature.suggestions.domain.ModelLook
import app.notekea.feature.suggestions.domain.Suggestion
import app.notekea.feature.suggestions.domain.tips.Tip

data class SuggestionsState(
    val suggestions: List<Suggestion> = emptyList(),
    val tip: Tip? = null,
    val learnt: Int = 0,
    val showsTips: Boolean = true,
    val isLoading: Boolean = true,
    val modelLook: ModelLook = ModelLook.READY,
    val hasModelQuestions: Boolean = false
)
