package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.route.Writes

/**
 * A page the request asks to keep as a note, in its own words and of no note of the vault it names: "save <address>
 * as a note", "lee <address> y pásalo a una nota". It is kept whole, by a clip: the turn's first call, offered alone.
 * Read first, the model wrote lines of its own (the E4B clipped 15 of 27 such requests, all right; of the others, 4).
 */
internal object KeptPage {
    /** Whether the turn's task asks so. */
    fun isAsked(state: TurnState): Boolean =
        state.writes == Writes.NEW_NOTE &&
            !isNoteNamed(state = state) &&
            WebAsked.isOnePageGiven(task = state.task)

    // Whether the note the frame says is meant is one the request's words name ("add it to my Lisbon trip note").
    // One the model only picked for the page's subject is no note of the request: the E2B picked one in 14 of 27
    // such requests and appended the page to it (2026-12-03).
    private fun isNoteNamed(state: TurnState): Boolean {
        val meant = state.frame?.meant ?: return false
        return WebAsked.names(title = meant.nameWithoutExtension, task = state.task)
    }
}
