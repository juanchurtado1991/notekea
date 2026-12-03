package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.loop.TurnState

/**
 * A page the request asks to keep as a note, in its own words and of no note of the vault: "save <address> as a
 * note", "lee <address> y pásalo a una nota". It is kept whole, by a clip: the turn's first call, offered alone. Read
 * first, the model wrote lines of its own (the E4B clipped 15 of 27 such requests, all right; of the 12 others, 4).
 */
internal object KeptPage {
    /** Whether the turn's task asks so. */
    fun isAsked(state: TurnState): Boolean =
        state.frame?.meant == null && WebAsked.isPageKept(task = state.task)
}
