package app.notekea.feature.chat.presentation.model

import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.DonePlan
import app.notekea.feature.chat.domain.actions.FoundNotes
import app.notekea.feature.chat.domain.actions.PlanPaths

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
    val isOver: Boolean get() = shown.isNotEmpty()

    val unclearDay: ActionProblem.DayUnclear?
        get() = (problem as? ActionProblem.DayUnclear)
            ?.takeIf { status == ActionStatus.PROPOSED && chosen.any { it.isForToday } }

    val current: List<ActionStep> get() = if (left.isEmpty()) steps else PlanPaths.of(steps, left)

    val chosen: List<ActionStep> get() = current.filterIndexed { index, _ ->
        index !in left
    }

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
