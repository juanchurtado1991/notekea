package app.notekea.chat.domain.guards

import app.notekea.chat.domain.loop.OfferedTools
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnState

/**
 * The one place that decides whether a call is held back: the first rule that holds it is the only one told. A move a
 * rule asked for is held back only by a ban or a step that comes before it; and no rule asks for a move a ban refused,
 * or one the next call has no tool for.
 */
internal class TurnRules(val rules: List<TurnRule>) {
    init {
        // Told once by its name, the second of two that share it would never be told.
        require(rules.distinctBy { it.name }.size == rules.size)
    }

    /** The hold of [call], else null; [next] are the tools its next call may be. */
    suspend fun heldOf(
        call: ToolCall,
        state: TurnState,
        tool: ChatTool?,
        next: ToolRegistry = state.tools
    ): Hold? {
        if (tool == null) return Hold("(No tool \"${call.name}\". Call one of the tools listed.)")
        val move = Move.of(call, tool)
        val left = OfferedTools.leftOf(state, next)

        return rules
            .filter {
                move in it.holds
            }.firstNotNullOfOrNull { heldBy(it, move, call, state, left) }
    }

    private suspend fun heldBy(
        rule: TurnRule,
        move: Move,
        call: ToolCall,
        state: TurnState,
        left: ToolRegistry
    ): Hold? = when (rule) {
        is TurnRule.Ban -> {
            rule.hold(call, state)?.also { state.banned += move }
        }

        is TurnRule.Correction -> {
            rule
                .takeIf { canTell(it, move, state, left) }
                ?.hold(call, state)
                ?.also {
                    state.told.add(Told.RULE, rule.name)
                    state.holds += it
                    if (it.isForGood) state.closed += move
                    if (it.worked != null) state.found += Found(it.worked, FoundOrigin.WORKED)
                    rule.asks?.let { asked -> state.asked += asked }
                }
        }
    }

    private fun canTell(
        rule: TurnRule.Correction,
        move: Move,
        state: TurnState,
        left: ToolRegistry
    ): Boolean {
        val isSaid = rule.times == Times.ONCE && state.told.has(Told.RULE, rule.name)
        val isGivingWay = rule.yields && isAsked(move, state)
        val isPossible = rule.asks?.let { canMake(it, state, left) } ?: true

        return !isSaid &&
            !isGivingWay &&
            isPossible
    }

    private fun canMake(move: Move, state: TurnState, left: ToolRegistry): Boolean {
        val hasTool = move.tool == null || left[move.tool] != null
        return hasTool && move !in state.banned
    }

    // Asked by a rule this turn, or by the last tool's result ("ask_user with them as the options").
    private fun isAsked(move: Move, state: TurnState): Boolean {
        val isToolAsking = move == Move.ASK && state.found
            .lastOrNull()
            ?.result
            ?.isAsking == true
        return isToolAsking || move in state.asked
    }
}
