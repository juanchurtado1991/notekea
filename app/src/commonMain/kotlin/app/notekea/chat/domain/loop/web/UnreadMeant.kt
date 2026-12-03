package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.loop.TurnState
import app.notekea.core.notes.domain.RelativePath

/**
 * The note a task of the web means, unread when the turn has a page to read: the loop reads it itself, with the page
 * ([ReadAhead]). Left to the model, the E2B answered 26 of its 50 requests of a note and the web from the page alone,
 * and each of the 32 the 12B got right with a page had read both (2026-12-02).
 */
internal object UnreadMeant {
    /** The note the loop reads now: the one the task means, beside a page the turn may read; told once. */
    fun noteOf(state: TurnState): RelativePath? {
        val note = state.frame?.meant?.takeIf { state.isWeb } ?: return null
        val isRead = note in state.turn.reads.read
        val hasPage = UnreadPage.pagesOf(state = state).isNotEmpty()

        // Not beside a page kept whole: the clip reads it, and the note is no part of that.
        val isLeft =
            isRead ||
                !hasPage ||
                KeptPage.isAsked(state = state)

        if (isLeft) return null
        val isFirst = state.told.add(element = UNREAD)
        return note.takeIf { isFirst }
    }

    private const val UNREAD = "meant note unread"
}
