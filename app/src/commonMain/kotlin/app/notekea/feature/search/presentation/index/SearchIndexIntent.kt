package app.notekea.feature.search.presentation.index

import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.ui.mvi.FeedIntent

sealed interface SearchIndexIntent {
    data class OnNotesChange(val notes: List<NoteFile>, val isLoaded: Boolean) :
        SearchIndexIntent,
        FeedIntent

    data object OnDetailsToggle : SearchIndexIntent

    data object OnDetailsDismiss : SearchIndexIntent

    data object OnRebuildClick : SearchIndexIntent

    data object OnNoticeDismiss : SearchIndexIntent
}
