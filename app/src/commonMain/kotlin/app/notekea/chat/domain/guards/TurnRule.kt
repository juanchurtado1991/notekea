package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.turn.TurnState

/**
 * A reason to hold a call back, told to the model in its place. No rule holds back what another asks for: none asks
 * for a move a [Ban] refuses, and the one a [Correction] asks for is held only for how it is written.
 */
internal sealed interface TurnRule {
    /** What the rule is about, in a few words: no two share it. */
    val name: String

    /** The moves it may hold back, and no others. */
    val holds: Set<Move>

    /** The hold of the call, else null. */
    val hold: suspend (ToolCall, TurnState) -> Hold?

    /** What is never done: refused every time. */
    class Ban(
        override val name: String,
        override val holds: Set<Move>,
        override val hold: suspend (ToolCall, TurnState) -> Hold?
    ) : TurnRule

    /** What the model is asked to put right, once a turn unless [times] says otherwise. */
    class Correction(
        override val name: String,
        override val holds: Set<Move>,
        val times: Times = Times.ONCE,
        override val hold: suspend (ToolCall, TurnState) -> Hold?
    ) : TurnRule
}
