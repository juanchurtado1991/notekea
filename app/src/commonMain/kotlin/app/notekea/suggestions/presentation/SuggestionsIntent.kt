package app.notekea.suggestions.presentation

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.FeedIntent

/** What the Suggestions tab is told: the vault changed or shows, and the person's buttons. */
sealed interface SuggestionsIntent {
    /** The vault's [notes] and the [attachments] a link may point to. */
    data class OnVaultChange(
        val notes: Collection<NoteEntry>,
        val attachments: Collection<RelativePath>
    ) : SuggestionsIntent, FeedIntent

    data class OnShownChange(val isShown: Boolean) : SuggestionsIntent, FeedIntent

    /** A suggestion's action: Move to today, Open the note, Create the note, Compare them. */
    data class OnAct(val id: String) : SuggestionsIntent

    /** Not now: hidden for a week. */
    data class OnSnooze(val id: String) : SuggestionsIntent

    /** Don't suggest this again. */
    data class OnDismiss(val id: String) : SuggestionsIntent

    /** Look deeper with the model: the folders and the facts, asked of it now. */
    data object OnModelLook : SuggestionsIntent

    data object OnTipTry : SuggestionsIntent

    /** Got it: the tip is not shown again. */
    data object OnTipDone : SuggestionsIntent
}
