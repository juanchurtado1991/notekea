package app.notekea.feature.chat.domain.loop

import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.FoundOrigin
import app.notekea.feature.chat.domain.turn.TurnState

internal object MadeCalls {
    suspend fun record(
        call: ToolCall,
        tool: ChatTool,
        target: String,
        state: TurnState,
        shared: ToolResult?
    ) {
        val key = state.tools.keyOf(call, state.turn)

        // A shared name asked again counts as repeated, or the same append is made over and over.
        if (shared != null) {
            val isAgain = !state.told.add(Told.NOT_MADE, key)
            if (isAgain) state.repeated += key
            state.found += sharedOf(call, target, shared, isAgain)
            return
        }

        // A replaced change may be made back only once, or two changes would take turns forever.
        val isBack = key in state.replaced && state.told.add(Told.MADE_BACK, key)
        val isNew = state.made.add(key) || isBack
        if (!isNew) state.repeated += key

        val isChange = tool.effect == ToolEffect.PROPOSES

        if (!isNew) {
            state.found += madeAgainOf(call, target, key, isChange, state)
            return
        }

        val before = state.turn.work.changes
        state.foundAt[key] = state.found.size

        val result = StepRecall.resultOf(call, tool, state)
        state.found += Found(result, FoundOrigin.RESULT, call)

        // Changes are compared, not counted: a replacement leaves the proposal's size unchanged.
        val isRefused = tool.effect == ToolEffect.PROPOSES && state.turn.work.changes == before
        if (isRefused) state.made.remove(key)

        // At temperature 0 a model repeats a refused call forever, so the tool is withheld until another call.
        if (isRefused && !result.isOnce) state.withheld += call.name

        val isRefusedAgain = isRefused && key in state.refused

        if (isRefusedAgain) {
            state.repeated += key

            state.found += Found(
                "(${call.name} $target was refused the same way $AGAIN Correct what it says, or " +
                    "make another call.)",
                FoundOrigin.MADE_AGAIN,
                call
            )
        }

        if (isRefused) state.refused += key

        if (isChange && !isRefused) {
            val now = state.turn.work.changes

            state
                .changeOf
                .filterValues {
                    it !in now
                }.keys
                .forEach { state.replaced += it }

            state.replaced -= key

            now
                .firstOrNull {
                    it !in before
                }?.let { state.changeOf[key] = it }
        }
    }

    suspend fun notMade(call: ToolCall, told: ToolResult, state: TurnState): Boolean {
        val key = state.tools.keyOf(call, state.turn)
        val isAgain = !state.told.add(Told.NOT_MADE, "${call.name}:${call.arguments}:${told.forModel}")
        if (isAgain) state.repeated += key
        state.found += Found(told, FoundOrigin.HELD)
        return state.mustStop
    }

    private fun sharedOf(
        call: ToolCall,
        target: String,
        shared: ToolResult,
        isAgain: Boolean
    ): Found = if (isAgain) {
        Found(
            shared.copy("(${call.name} $target $AGAIN ${shared.forModel}"),
            FoundOrigin.MADE_AGAIN,
            call
        )
    } else {
        Found(shared, FoundOrigin.SHARED)
    }

    private fun madeAgainOf(
        call: ToolCall,
        target: String,
        key: String,
        isChange: Boolean,
        state: TurnState
    ): Found {
        val shown = StepRecall.againOf(key, state).takeUnless { isChange }
        if (shown != null) return shown

        val again = if (isChange) {
            val held = state.changeOf[key]?.let { it.notes + it.fields.values }?.joinToString() ?: target

            "(${call.name} $held is in the proposal: it was $AGAIN Add the next change the task asks " +
                "for, or call propose.)"
        } else {
            "(${call.name} $target $AGAIN Make a different call, with another tool.)"
        }

        return Found(again, FoundOrigin.MADE_AGAIN, call)
    }

    private const val AGAIN = "again: its result is above."
}
