package app.notekea.chat.domain.loop

import app.notekea.chat.domain.context.FittedContext
import app.notekea.chat.domain.context.StepMemory
import app.notekea.chat.domain.finish.AgentFinalAnswer
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.lookup.RecallTool
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.TurnState

/**
 * The loop's side of the memory of the turn's steps (`docs/agent-step-memory.md`): with one, the model is given
 * [RecallTool] and asks back what it read instead of keeping it in mind.
 */
internal object StepRecall {
    fun toolsOf(tools: ToolRegistry, memory: StepMemory?): ToolRegistry =
        if (memory == null) tools else ToolRegistry(tools = tools.tools + RecallTool())

    /** What [call] gave back; a recall is answered from what the turn kept aside. */
    suspend fun resultOf(call: ToolCall, tool: ChatTool, state: TurnState): String {
        if (tool !is RecallTool) return tool.run(call, state.turn).forModel

        return state.budget.recalled(
            about = call.text(name = RecallTool.ABOUT),
            entries = Found.textsOf(entries = state.found),
            hidden = state.hidden
        )
            ?: RecallTool.NOTHING
    }

    /**
     * What a read made again is told when its result is kept aside: the result again, whole, as "its result is
     * above" would not be true; null when it is still shown.
     */
    fun againOf(key: String, state: TurnState): String? {
        val at = state.foundAt[key]?.takeIf {
            it in state.hidden
        } ?: return null

        return AgentFinalAnswer.SHOWN_AGAIN + state.found[at].text
    }

    /** The prompt's results for the next step, the results it leaves hidden kept in [state]. */
    suspend fun shownOf(state: TurnState): FittedContext {
        val fitted = state.budget.shown(Found.textsOf(entries = state.found), state.dropped)
        state.drops += fitted.dropped
        state.hidden.clear()
        state.hidden += fitted.hidden
        return fitted
    }

    /** The results shown whole when the model picks its next step, the longer ones before them folded. */
    const val WHOLE_LAST = 3
}
