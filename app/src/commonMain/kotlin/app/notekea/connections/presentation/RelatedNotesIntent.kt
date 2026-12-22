package app.notekea.connections.presentation

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.FeedIntent

sealed interface RelatedNotesIntent {
    /** The active pane's note (null when none) and its [text] as the editor has it, at every edit. */
    data class OnNoteChange(
        val text: String,
        val note: RelativePath?
    ) : RelatedNotesIntent,
        FeedIntent

    data class OnNotesChange(val notes: List<RelativePath>) :
        RelatedNotesIntent,
        FeedIntent

    /** The index ended a run: what is related may have changed. */
    data class OnIndexChange(val isReady: Boolean) :
        RelatedNotesIntent,
        FeedIntent

    data object OnLinkedToggle : RelatedNotesIntent
}
