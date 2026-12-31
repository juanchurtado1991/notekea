package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.turn.AgentStep

internal object DoneAgain {
    fun of(step: AgentStep, done: List<ActionStep>): AgentStep {
        if (step !is AgentStep.Proposed || done.isEmpty()) return step

        val made = done.map { asAsked(it) }
        val left = step.steps.filterNot { asAsked(it) in made }

        return if (left.isEmpty()) step else step.copy(left)
    }

    private fun asAsked(step: ActionStep): ActionStep = step.copy(
        unmarked = null,
        line = step.line.takeUnless { step.kind.isComposed },
        pages = emptyList(),
        content = emptyList(),
        dropped = emptyList()
    )
}
