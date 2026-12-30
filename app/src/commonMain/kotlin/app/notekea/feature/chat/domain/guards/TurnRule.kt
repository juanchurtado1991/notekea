package app.notekea.feature.chat.domain.guards

import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.turn.TurnState

/** No rule may ask for a move a Ban refuses, and a Correction's move is held only for how it is written. */
internal sealed interface TurnRule {
    val name: String

    val holds: Set<Move>

    val hold: suspend (ToolCall, TurnState) -> Hold?

    class Ban(
        override val name: String,
        override val holds: Set<Move>,
        override val hold: suspend (ToolCall, TurnState) -> Hold?
    ) : TurnRule

    class Correction(
        override val name: String,
        override val holds: Set<Move>,
        val times: Times = Times.ONCE,
        override val hold: suspend (ToolCall, TurnState) -> Hold?
    ) : TurnRule
}
