package app.notekea.feature.connections.presentation.mentions

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.mentions.NoteMention
import app.notekea.core.ui.mvi.FeedIntent

sealed interface NoteMentionsIntent {
    data class OnNoteChange(val note: RelativePath?) : NoteMentionsIntent, FeedIntent

    data class OnNotesChange(val notes: Map<RelativePath, NoteEntry>) : NoteMentionsIntent, FeedIntent

    data class OnLink(val mention: NoteMention) : NoteMentionsIntent

    data object OnRetry : NoteMentionsIntent
}
