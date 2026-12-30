package app.notekea.feature.chat.domain.loop

import app.notekea.feature.chat.domain.context.FittedContext
import app.notekea.feature.chat.domain.context.StepMemory
import app.notekea.feature.chat.domain.finish.AgentFinalAnswer
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolRegistry
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.lookup.RecallTool
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.FoundOrigin
import app.notekea.feature.chat.domain.turn.TurnState

internal object StepRecall {
    fun toolsOf(tools: ToolRegistry, memory: StepMemory?): ToolRegistry =
        if (memory == null) tools else ToolRegistry(tools.tools + RecallTool())

    suspend fun resultOf(call: ToolCall, tool: ChatTool, state: TurnState): ToolResult {
        val recalled = if (tool is RecallTool) {
            state.budget.recalled(
                call.text(RecallTool.ABOUT),
                Found.textsOf(state.found),
                state.hidden
            )
        } else {
            null
        }

        return recalled?.let { ToolResult(it) } ?: tool.run(call, state.turn)
    }

    fun againOf(key: String, state: TurnState): Found? {
        val at = state.foundAt[key]?.takeIf {
            it in state.hidden
        } ?: return null

        val first = state.found[at].result
        return Found(first.copy(AgentFinalAnswer.SHOWN_AGAIN + first.forModel), FoundOrigin.SHOWN_AGAIN)
    }

    suspend fun shownOf(state: TurnState): FittedContext {
        val fitted = state.budget.fit(Found.textsOf(state.found), state.dropped)
        state.drops += fitted.dropped
        state.hidden.clear()
        state.hidden += fitted.hidden
        return fitted
    }
}
