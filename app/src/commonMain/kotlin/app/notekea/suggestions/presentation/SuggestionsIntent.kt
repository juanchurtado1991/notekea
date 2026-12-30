package app.notekea.suggestions.presentation

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.FeedIntent

sealed interface SuggestionsIntent {
    data class OnVaultChange(
        val notes: Collection<NoteEntry>,
        val attachments: Collection<RelativePath>
    ) : SuggestionsIntent, FeedIntent

    data class OnShownChange(val isShown: Boolean) : SuggestionsIntent, FeedIntent

    data class OnAct(val id: String) : SuggestionsIntent

    data class OnSnooze(val id: String) : SuggestionsIntent

    data class OnDismiss(val id: String) : SuggestionsIntent

    data object OnModelLook : SuggestionsIntent

    data object OnTipTry : SuggestionsIntent

    data object OnTipDone : SuggestionsIntent
}
