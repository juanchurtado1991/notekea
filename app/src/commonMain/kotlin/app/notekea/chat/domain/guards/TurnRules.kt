package app.notekea.chat.domain.guards

import app.notekea.chat.domain.loop.OfferedTools
import app.notekea.chat.domain.loop.ReadFirst
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.TurnState

/**
 * The one place that decides whether a call is held back: the first rule that holds it is the only one told. A move a
 * rule asked for is held back only by a ban or a step that comes before it; and no rule asks for a move a ban refused,
 * or one the next call has no tool for. The [reads], looked at before every rule, hold a call by reading first.
 */
internal class TurnRules(
    val rules: List<TurnRule>,
    private val reads: List<ReadsFirst> = emptyList()
) {
    init {
        val clash = RuleClash.of(rules = rules)
        require(value = clash.isEmpty()) { clash.joinToString(separator = "\n") }
    }

    /** The read the loop makes itself in place of [call], the first of [reads] that holds it; else null. */
    suspend fun readFirstOf(call: ToolCall, state: TurnState): ReadFirst? =
        reads.firstNotNullOfOrNull { it.readOf(call = call, state = state) }

    /** What the model is told in place of [call], else null; [next] are the tools its next call may be. */
    suspend fun heldOf(
        call: ToolCall,
        state: TurnState,
        tool: ChatTool?,
        next: ToolRegistry = state.tools
    ): String? {
        if (tool == null) return "(No tool \"${call.name}\". Call one of the tools listed.)"
        val move = Move.of(call = call, tool = tool)
        val left = OfferedTools.leftOf(state = state, next = next)

        return rules
            .filter {
                move in it.holds
            }
            .firstNotNullOfOrNull { heldBy(it, move, call, state, left) }
    }

    private suspend fun heldBy(
        rule: TurnRule,
        move: Move,
        call: ToolCall,
        state: TurnState,
        left: ToolRegistry
    ): String? = when (rule) {
        is TurnRule.Ban -> {
            rule.told(call, state)?.also { state.banned += move }
        }

        is TurnRule.Correction -> {
            rule
                .takeIf { canTell(rule = it, move = move, state = state, left = left) }
                ?.told(call, state)
                ?.also {
                    state.told += rule.name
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
        val isSaid = rule.times == Times.ONCE && rule.name in state.told
        val isGivingWay = rule.against == Against.YIELDS && isAsked(move = move, state = state)
        val isPossible = rule.asks?.let { canMake(move = it, state = state, left = left) } ?: true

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
        val last = state.found.lastOrNull()?.text
        val isToolAsking = move == Move.ASK && last?.contains(other = AskUserTool.NAME) == true
        return isToolAsking || move in state.asked
    }
}
