package app.notekea.chat.presentation.model

import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.DonePlan
import app.notekea.chat.domain.actions.FoundNotes

/**
 * What the chat did or proposes for a request that is not a question: the tables it [found], the steps [shown] at once,
 * the [steps] on the card, those the person [left] out (by index), what was [done], or the [problem] that stopped it.
 */
data class ChatAction(
    val status: ActionStatus,
    val found: List<FoundNotes> = emptyList(),
    val shown: List<ActionStep> = emptyList(),
    val steps: List<ActionStep> = emptyList(),
    val done: DonePlan? = null,
    val problem: ActionProblem? = null,
    val left: Set<Int> = emptySet()
) {
    /**
     * A request that only showed a note leaves nothing to continue, so the next message is its own; a change made still
     * may be continued.
     */
    val isOver: Boolean get() = shown.isNotEmpty()

    /** The steps Do it makes: those still checked. */
    val chosen: List<ActionStep> get() = steps.filterIndexed { index, _ ->
        index !in left
    }

    /**
     * The step at [index] left out, or back: the steps that need a note it makes go out with it, and those that make a
     * note it needs come back with it.
     */
    fun toggled(index: Int): ChatAction {
        val isLeaving = index !in left

        val along = generateSequence(setOf(index)) { found ->
            val more = steps.indices.filter { step ->
                found.any { if (isLeaving) isFor(step, it) else isFor(it, step) }
            }

            (found + more).takeIf { it.size > found.size }
        }.last()

        return copy(left = if (isLeaving) left + along else left - along)
    }

    // Whether the step at [index] needs a note the one at [maker] makes.
    private fun isFor(index: Int, maker: Int): Boolean = steps[index].needed.any { it in steps[maker].made }
}
