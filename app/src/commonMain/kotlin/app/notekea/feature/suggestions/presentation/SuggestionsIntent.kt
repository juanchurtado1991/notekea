package app.notekea.feature.suggestions.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.ui.mvi.FeedIntent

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
