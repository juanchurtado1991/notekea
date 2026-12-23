package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.Writes

/**
 * A page the request asks to keep as a note, in its own words and of no note of the vault it names: "save <address>
 * as a note", "lee <address> y pásalo a una nota". It is kept whole, by a clip: the turn's first call, offered alone.
 * Read first, the model writes lines of its own; a clip keeps the page as it is.
 */
internal object KeptPage {
    /** Whether the turn's task asks so. */
    fun isAsked(state: TurnState): Boolean =
        state.writes == Writes.NEW_NOTE &&
            !isNoteNamed(state) &&
            WebAsked.isOnePageGiven(state.task)

    /** Whether the turn's next call is its clip: the first one. */
    fun isNext(state: TurnState): Boolean = state.isFirst && isAsked(state)

    // Whether the note the frame says is meant is one the request's words name ("add it to my Lisbon trip note").
    // One the model only picked for the page's subject is no note of the request, and the page is not appended to it.
    private fun isNoteNamed(state: TurnState): Boolean {
        val meant = state.frame?.meant ?: return false
        return WebAsked.names(meant.nameWithoutExtension, state.task)
    }
}
