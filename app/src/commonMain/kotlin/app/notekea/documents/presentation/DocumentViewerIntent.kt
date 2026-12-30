package app.notekea.documents.presentation

import app.notekea.core.notes.domain.NoteFile

sealed interface DocumentViewerIntent {
    data class OnReveal(val range: IntRange, val count: Int) : DocumentViewerIntent

    data class OnPageShown(val page: Int) : DocumentViewerIntent

    data class OnFileSeen(val file: NoteFile) : DocumentViewerIntent

    data object OnOpenInApp : DocumentViewerIntent
}
