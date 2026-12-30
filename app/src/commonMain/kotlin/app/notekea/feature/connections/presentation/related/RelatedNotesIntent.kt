package app.notekea.feature.connections.presentation.related

import app.notekea.core.common.files.RelativePath
import app.notekea.core.ui.mvi.FeedIntent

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
