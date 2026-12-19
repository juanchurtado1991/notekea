package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.AgentStep

/**
 * A message that goes on with a request already done is worked on with it, so the card may hold its steps again:
 * "ponlo también en la nota del launch" added the task to 1-1 Ana a second time (fresh 8, batch 20c). A step the
 * person already made is left out of the new card; a card of nothing but them is kept as it is.
 */
internal object DoneAgain {
    fun of(step: AgentStep, done: List<ActionStep>): AgentStep {
        if (step !is AgentStep.Proposed || done.isEmpty()) return step

        val left = step.steps.filterNot { proposed ->
            done.any { it.isSame(other = proposed) }
        }

        return if (left.isEmpty()) step else step.copy(steps = left)
    }

    private fun ActionStep.isSame(other: ActionStep): Boolean =
        kind == other.kind &&
            notes == other.notes &&
            target == other.target &&
            folder == other.folder &&
            title == other.title &&
            text == other.text
}
