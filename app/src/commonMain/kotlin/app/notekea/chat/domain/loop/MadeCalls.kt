package app.notekea.chat.domain.loop

import app.notekea.chat.domain.loop.OfferedTools.AGAIN
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnState

/**
 * What a call made leaves in the turn (`docs/agent-loop.md`, step 5): its result, or what the model is told of a call
 * made again or refused, and the tools held back until another call is made.
 */
internal object MadeCalls {
    /** [call] of [tool] on [target] recorded in [state]; [shared] says what a name several notes share means. */
    suspend fun record(
        call: ToolCall,
        tool: ChatTool,
        target: String,
        state: TurnState,
        shared: String?
    ) {
        val key = state.tools.keyOf(call, state.turn)

        // A change another one took the place of is not in the proposal: made again it goes back in, once, or two of
        // them would take turns. Three books appended, then two, then the three again left two (first batch's web 6,
        // 2026-12-15).
        val isBack = key in state.replaced && state.told.add(element = "$BACK$key")
        val isNew = state.made.add(key) || isBack
        if (!isNew) state.repeated += key

        // A shared name asked again counts as made again, or the same append to "Ideas" is made over and over.
        if (shared != null) {
            state.found += sharedOf(call = call, target = target, shared = shared, isNew = isNew)
            return
        }

        // A change asked again is in the proposal already: the next one, or the end, is what is left.
        val isChange = tool.effect == ToolEffect.PROPOSES

        if (!isNew) {
            state.found += madeAgainOf(call, target, key, isChange, state)
            return
        }

        val before = state.turn.work.changes
        state.foundAt[key] = state.found.size

        state.found += Found(
            text = StepRecall.resultOf(call = call, tool = tool, state = state),
            origin = FoundOrigin.RESULT
        )

        // A change not added (refused, or held back with a question) may be asked again as it was.
        // The changes are compared, not their count: a change put in an earlier one's place leaves the
        // proposal's size as it was.
        val isRefused = tool.effect == ToolEffect.PROPOSES && state.turn.work.changes == before
        if (isRefused) state.made.remove(element = key)

        // A refused tool is not offered until another call is made: at temperature 0 a model makes the same
        // refused call again and again.
        if (isRefused) state.withheld += call.name

        // Refused again as it was, it counts as made again and is not offered next: refused over and over, it
        // ends the turn.
        val isRefusedAgain = isRefused && key in state.refused

        if (isRefusedAgain) {
            state.repeated += key

            state.found += Found(
                text = "(${call.name} $target was refused the same way $AGAIN Correct what it says, or " +
                    "make another call.)",
                origin = FoundOrigin.MADE_AGAIN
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
                }
                .keys
                .forEach { state.replaced += it }

            state.replaced -= key

            now.firstOrNull {
                it !in before
            }?.let { state.changeOf[key] = it }
        }
    }

    /**
     * [call], held or a show that failed: the model is told [told] instead. The same call told the same again counts as
     * made again (the review of 2026-12-19, L4); one told something new, as the next note to read, is progress. True
     * when the turn must then stop, even on an ending call, which a turn that must stop is still offered.
     */
    suspend fun notMade(call: ToolCall, told: String, state: TurnState): Boolean {
        val key = state.tools.keyOf(call, state.turn)
        val isAgain = !state.told.add(element = "$NOT_MADE${call.name}:${call.arguments}:$told")
        if (isAgain) state.repeated += key
        state.found += Found(text = told, origin = FoundOrigin.HELD)
        return state.mustStop
    }

    // A shared name called again is told it was made again; the first time, what the name means.
    private fun sharedOf(
        call: ToolCall,
        target: String,
        shared: String,
        isNew: Boolean
    ): Found = if (isNew) {
        Found(text = shared, origin = FoundOrigin.SHARED)
    } else {
        Found(text = "(${call.name} $target $AGAIN $shared", origin = FoundOrigin.MADE_AGAIN)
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
        if (shown != null) return Found(text = shown, origin = FoundOrigin.SHOWN_AGAIN)

        val again = if (isChange) {
            "(${call.name} $target is in the proposal: it was $AGAIN Add the next change the task asks " +
                "for, or call propose.)"
        } else {
            "(${call.name} $target $AGAIN Make a different call, with another tool.)"
        }

        return Found(text = again, origin = FoundOrigin.MADE_AGAIN)
    }

    private const val BACK = "back "
    private const val NOT_MADE = "not made "
}
