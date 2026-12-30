package app.notekea.connections.presentation

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.FeedIntent

sealed interface RelatedNotesIntent {
    data class OnNoteChange(val text: String, val note: RelativePath?) :
        RelatedNotesIntent,
        FeedIntent

    data class OnNotesChange(val notes: List<RelativePath>) :
        RelatedNotesIntent,
        FeedIntent

    data class OnIndexChange(val isReady: Boolean) :
        RelatedNotesIntent,
        FeedIntent

    data object OnLinkedToggle : RelatedNotesIntent
}
