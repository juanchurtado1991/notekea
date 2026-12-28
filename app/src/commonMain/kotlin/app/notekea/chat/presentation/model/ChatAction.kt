package app.notekea.chat.presentation.model

import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.DonePlan
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.PlanPaths
import app.notekea.core.notes.domain.RelativePath

/**
 * What the chat did or proposes for a request that is not a question: the tables it [found], the steps [shown] at once,
 * the [steps] on the card, those the person [left] out (by index), what was [done], why some are not on it
 * ([leftOut]), or the [problem] that stopped it.
 */
data class ChatAction(
    val status: ActionStatus,
    val found: List<FoundNotes> = emptyList(),
    val shown: List<ActionStep> = emptyList(),
    val steps: List<ActionStep> = emptyList(),
    val done: DonePlan? = null,
    val problem: ActionProblem? = null,
    val left: Set<Int> = emptySet(),
    val leftOut: List<ActionProblem> = emptyList()
) {
    /**
     * A request that only showed a note leaves nothing to continue, so the next message is its own; a change made still
     * may be continued.
     */
    val isOver: Boolean get() = shown.isNotEmpty()

    /** The notes that may be today's, while the card waits to be told which one takes its change; empty otherwise. */
    val possibleDays: List<RelativePath>
        get() = (problem as? ActionProblem.DayUnclear)?.notes.takeIf { status == ActionStatus.PROPOSED }.orEmpty()

    /** [steps] as they are with those [left] out: a change of a note no longer moved finds it where it is. */
    val current: List<ActionStep> get() = if (left.isEmpty()) steps else PlanPaths.of(steps, left)

    /** The steps Do it makes: those still checked. */
    val chosen: List<ActionStep> get() = current.filterIndexed { index, _ ->
        index !in left
    }

    /**
     * The step at [index] left out, or back: the steps that need a note it makes go out with it, and those that make a
     * note it needs come back with it.
     */
    fun toggled(index: Int): ChatAction {
        val isLeaving = index !in left
        val makers = PlanPaths.makersOf(steps)

        val along = generateSequence(setOf(index)) { found ->
            val more = if (isLeaving) {
                steps.indices.filter { step -> makers[step].any { it in found } }
            } else {
                found.flatMap { makers[it] }
            }

            (found + more).takeIf { it.size > found.size }
        }.last()

        return copy(left = if (isLeaving) left + along else left - along)
    }
}
