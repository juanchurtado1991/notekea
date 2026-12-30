package app.notekea.feature.documents.presentation

import app.notekea.core.notes.domain.files.NoteFile

sealed interface DocumentViewerIntent {
    data class OnReveal(val range: IntRange, val count: Int) : DocumentViewerIntent

    data class OnPageShown(val page: Int) : DocumentViewerIntent

    data class OnFileSeen(val file: NoteFile) : DocumentViewerIntent

    data object OnOpenInApp : DocumentViewerIntent
}
