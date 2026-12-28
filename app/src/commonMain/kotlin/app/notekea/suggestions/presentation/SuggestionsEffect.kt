package app.notekea.suggestions.presentation

import app.notekea.core.notes.domain.RelativePath
import app.notekea.suggestions.domain.Tip

sealed interface SuggestionsEffect {
    data class OpenNote(
        val path: RelativePath,
        val place: IntRange
    ) : SuggestionsEffect

    /** The note a link of [source] names ([target]) made, and opened. */
    data class CreateNote(
        val source: RelativePath,
        val target: String
    ) : SuggestionsEffect

    data class Compare(
        val path: RelativePath,
        val other: RelativePath
    ) : SuggestionsEffect

    /** The chat asked to make the study cards of the note at [path]. */
    data class MakeCards(val path: RelativePath) : SuggestionsEffect

    /** The note at [path] moved into [folder], its links updated as a move in the tree does. */
    data class MoveNote(
        val path: RelativePath,
        val folder: RelativePath
    ) : SuggestionsEffect

    /** The note at [path] was written: an editor that has it open takes the new text. */
    data class NoteRewritten(val path: RelativePath) : SuggestionsEffect

    /** Today's note could not be had: the sidebar opens it, and asks or says why not. */
    data object OpenToday : SuggestionsEffect

    data class TryTip(val tip: Tip) : SuggestionsEffect
}
