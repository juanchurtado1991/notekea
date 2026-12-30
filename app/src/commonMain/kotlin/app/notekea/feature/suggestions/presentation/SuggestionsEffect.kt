package app.notekea.feature.suggestions.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.suggestions.domain.tips.Tip

sealed interface SuggestionsEffect {
    data class OpenNote(val path: RelativePath, val place: IntRange) : SuggestionsEffect

    data class CreateNote(val source: RelativePath, val target: String) : SuggestionsEffect

    data class Compare(val path: RelativePath, val other: RelativePath) : SuggestionsEffect

    data class MakeCards(val path: RelativePath) : SuggestionsEffect

    data class MoveNote(val path: RelativePath, val folder: RelativePath) : SuggestionsEffect

    data class NoteRewritten(val path: RelativePath) : SuggestionsEffect

    data object OpenToday : SuggestionsEffect

    data class TryTip(val tip: Tip) : SuggestionsEffect
}
