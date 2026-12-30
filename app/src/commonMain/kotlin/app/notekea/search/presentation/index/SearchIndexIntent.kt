package app.notekea.search.presentation.index

import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.presentation.FeedIntent

sealed interface SearchIndexIntent {
    data class OnNotesChange(val notes: List<NoteFile>, val isLoaded: Boolean) :
        SearchIndexIntent,
        FeedIntent

    data object OnDetailsToggle : SearchIndexIntent

    data object OnDetailsDismiss : SearchIndexIntent

    data object OnRebuildClick : SearchIndexIntent

    data object OnNoticeDismiss : SearchIndexIntent
}
