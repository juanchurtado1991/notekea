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

        val made = done.map { asAsked(it) }
        val left = step.steps.filterNot { asAsked(it) in made }

        return if (left.isEmpty()) step else step.copy(left)
    }

    // The step without what was written for its card; a composed step's line is its file as it was then.
    private fun asAsked(step: ActionStep): ActionStep = step.copy(
        line = step.line.takeUnless { step.kind.isComposed },
        pages = emptyList(),
        content = emptyList(),
        dropped = emptyList()
    )
}
