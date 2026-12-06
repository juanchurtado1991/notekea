package app.notekea.suggestions.presentation

import app.notekea.core.notes.domain.RelativePath
import app.notekea.suggestions.domain.Tip

/** What the window does for the Suggestions tab. */
sealed interface SuggestionsEffect {
    /** The note at [path] opened, at [place] of its body. */
    data class OpenNote(
        val path: RelativePath,
        val place: IntRange
    ) : SuggestionsEffect

    /** The note a link of [source] names ([target]) made, and opened. */
    data class CreateNote(
        val source: RelativePath,
        val target: String
    ) : SuggestionsEffect

    /** The note at [path] and the [other] opened side by side. */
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

    /** The note at [path] was written from [original]: an editor that has it open takes the new text. */
    data class NoteRewritten(
        val path: RelativePath,
        val original: String
    ) : SuggestionsEffect

    /** What [tip] teaches, opened. */
    data class TryTip(val tip: Tip) : SuggestionsEffect
}
