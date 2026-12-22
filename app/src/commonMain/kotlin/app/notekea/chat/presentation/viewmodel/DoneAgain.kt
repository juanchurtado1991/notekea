package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.AgentStep

/**
 * A message continuing a request already done is worked on with it, so the card may repeat its steps: steps the person
 * already made are left out, unless the card holds nothing else.
 */
internal object DoneAgain {
    fun of(step: AgentStep, done: List<ActionStep>): AgentStep {
        if (step !is AgentStep.Proposed || done.isEmpty()) return step

        val left = step.steps.filterNot { proposed ->
            done.any { it.isSame(proposed) }
        }

        return if (left.isEmpty()) step else step.copy(left)
    }

    private fun ActionStep.isSame(other: ActionStep): Boolean =
        kind == other.kind &&
            notes == other.notes &&
            target == other.target &&
            folder == other.folder &&
            title == other.title &&
            text == other.text
}
