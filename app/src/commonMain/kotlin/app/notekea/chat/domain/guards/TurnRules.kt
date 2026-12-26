package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnState

/** The one place that decides whether a call is held back: the first rule that holds it is the only one told. */
internal class TurnRules(val rules: List<TurnRule>) {
    init {
        // Told once by its name, the second of two that share it would never be told.
        require(rules.distinctBy { it.name }.size == rules.size)
    }

    /** The hold of [call], else null. */
    suspend fun heldOf(call: ToolCall, state: TurnState, tool: ChatTool?): Hold? {
        if (tool == null) return Hold("(No tool \"${call.name}\". Call one of the tools listed.)")
        val move = Move.of(call, tool)

        return rules
            .filter {
                move in it.holds
            }.firstNotNullOfOrNull { heldBy(it, move, call, state) }
    }

    private suspend fun heldBy(
        rule: TurnRule,
        move: Move,
        call: ToolCall,
        state: TurnState
    ): Hold? = when (rule) {
        is TurnRule.Ban -> {
            rule.hold(call, state)?.also { state.banned += move }
        }

        is TurnRule.Correction -> {
            rule
                .takeUnless { it.times == Times.ONCE && state.told.has(Told.RULE, it.name) }
                ?.hold(call, state)
                ?.also {
                    state.told.add(Told.RULE, rule.name)
                    if (it.worked != null) state.found += Found(it.worked, FoundOrigin.WORKED)
                }
        }
    }
}
