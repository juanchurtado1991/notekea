package app.notekea.chat.domain.loop.rules

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.tool.ToolCall

/**
 * A reason to hold a call back, told to the model in its place. A rule says by its type what it can do, so a ban
 * that asks for something, or a rule that does not say how it stands with the others, does not compile.
 */
internal sealed interface TurnRule {
    /** What the rule is about, in a few words: no two share it. */
    val name: String

    /** The moves it may hold back, and no others. */
    val holds: Set<Move>

    /** What the model is told when the call is held back, else null. */
    val told: suspend (ToolCall, TurnState) -> String?

    /**
     * What is never done, whatever another rule asks for: refused every time. Once refused, no rule asks for the
     * move again this turn.
     */
    class Ban(
        override val name: String,
        override val holds: Set<Move>,
        override val told: suspend (ToolCall, TurnState) -> String?
    ) : TurnRule

    /**
     * What the model is asked to put right. [asks] is the move it must make first, null when it is the held one made
     * otherwise; [against] says what happens when another rule asked for the move this one holds.
     */
    class Correction(
        override val name: String,
        override val holds: Set<Move>,
        val against: Against,
        val asks: Move?,
        val times: Times = Times.ONCE,
        override val told: suspend (ToolCall, TurnState) -> String?
    ) : TurnRule
}
