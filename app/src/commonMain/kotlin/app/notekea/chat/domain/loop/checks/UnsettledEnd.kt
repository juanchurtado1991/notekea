package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.loop.TurnState

/**
 * A turn held back for a question it must ask, which [OtherTargets] tells it: the request could be about any of
 * several, so the next call may only be ask_user.
 */
internal object UnsettledEnd {
    /** Whether the next call may only be ask_user: the turn was held back for a question it must ask. */
    fun mustAsk(state: TurnState): Boolean = MUST_ASK in state.told

    const val MUST_ASK = "must ask"
}
