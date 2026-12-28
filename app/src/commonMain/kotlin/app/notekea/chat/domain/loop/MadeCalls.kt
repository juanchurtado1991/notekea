package app.notekea.chat.domain.loop

import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.work.Told
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnState

/**
 * What a call made leaves in the turn: its result, or what the model is told of a call made again or refused, and the
 * tools held back until another call is made.
 */
internal object MadeCalls {
    /** [call] of [tool] on [target] recorded in [state]; [shared] says what a name several notes share means. */
    suspend fun record(
        call: ToolCall,
        tool: ChatTool,
        target: String,
        state: TurnState,
        shared: ToolResult?
    ) {
        val key = state.tools.keyOf(call, state.turn)

        // A name several notes share, asked again, counts as made again, or the same append to "Ideas" is made over
        // and over. Not made: called once more as the path of the one at the root, it is a new call.
        if (shared != null) {
            val isAgain = !state.told.add(Told.NOT_MADE, key)
            if (isAgain) state.repeated += key
            state.found += sharedOf(call, target, shared, isAgain)
            return
        }

        // A change another one took the place of is not in the proposal: made again it goes back in, once, or two of
        // them would take turns: three books appended, then two, then the three again would leave two.
        val isBack = key in state.replaced && state.told.add(Told.MADE_BACK, key)
        val isNew = state.made.add(key) || isBack
        if (!isNew) state.repeated += key

        // A change asked again is in the proposal already: the next one, or the end, is what is left.
        val isChange = tool.effect == ToolEffect.PROPOSES

        if (!isNew) {
            state.found += madeAgainOf(call, target, key, isChange, state)
            return
        }

        val before = state.turn.work.changes
        state.foundAt[key] = state.found.size

        val result = StepRecall.resultOf(call, tool, state)
        state.found += Found(result, FoundOrigin.RESULT, call)

        // A change not added (refused, or held back with a question) may be asked again as it was.
        // The changes are compared, not their count: a change put in an earlier one's place leaves the
        // proposal's size as it was.
        val isRefused = tool.effect == ToolEffect.PROPOSES && state.turn.work.changes == before
        if (isRefused) state.made.remove(key)

        // A refused tool is not offered until another call is made: at temperature 0 a model makes the same
        // refused call again and again. One told once is: made again, it is added.
        if (isRefused && !result.isOnce) state.withheld += call.name

        // Refused again as it was, it counts as made again and is not offered next: refused over and over, it
        // ends the turn.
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

        // Each call's change, so the one whose change left the proposal is known.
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

    /**
     * [call], held or a show that failed: the model is told [told] instead. The same call told the same again counts as
     * made again; one told something new, as the next note to read, is progress. True when the turn must then stop,
     * even on an ending call, which a turn that must stop is still offered.
     */
    suspend fun notMade(call: ToolCall, told: ToolResult, state: TurnState): Boolean {
        val key = state.tools.keyOf(call, state.turn)
        val isAgain = !state.told.add(Told.NOT_MADE, "${call.name}:${call.arguments}:${told.forModel}")
        if (isAgain) state.repeated += key
        state.found += Found(told, FoundOrigin.HELD)
        return state.mustStop
    }

    // A shared name called again is told it was made again; the first time, what the name means.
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

    // A read made again whose result is kept aside is shown it whole again; any other call made again is told so.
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
            // As it was added: a folder or a day left out of it is not said back.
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
