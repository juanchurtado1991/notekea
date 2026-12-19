package app.notekea.chat.domain.guards

import app.notekea.chat.domain.loop.ReadFirst
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.turn.TurnState

/** A hold the loop answers by reading first: the read it makes in place of a call, and what the model is told. */
internal fun interface ReadsFirst {
    /** The read made before [call], else null when [call] is not held. */
    suspend fun readOf(call: ToolCall, state: TurnState): ReadFirst?
}
