package app.notekea.connections.presentation

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.mentions.NoteMention
import app.notekea.core.presentation.FeedIntent

sealed interface NoteMentionsIntent {
    data class OnNoteChange(val note: RelativePath?) : NoteMentionsIntent, FeedIntent

    data class OnNotesChange(val notes: Map<RelativePath, NoteEntry>) : NoteMentionsIntent, FeedIntent

    data class OnLink(val mention: NoteMention) : NoteMentionsIntent

    data object OnRetry : NoteMentionsIntent
}
