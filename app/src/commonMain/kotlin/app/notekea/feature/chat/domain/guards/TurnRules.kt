package app.notekea.feature.chat.domain.guards

import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.FoundOrigin
import app.notekea.feature.chat.domain.turn.TurnState

internal class TurnRules(val rules: List<TurnRule>) {
    init {
        // A rule is told once by its name, so a second sharing it would never be told.
        require(rules.distinctBy { it.name }.size == rules.size)
    }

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
