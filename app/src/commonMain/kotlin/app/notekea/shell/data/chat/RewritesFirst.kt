package app.notekea.shell.data.chat

import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlanPaths

/** Rewrites go first: each was made from the note as it was, and other steps must land on top. */
internal object RewritesFirst {
    fun ordered(steps: List<ActionStep>): List<ActionStep> {
        val rewrites = steps
            .withIndex()
            .filter { (_, step) -> step.kind == ActionKind.REWRITE_NOTE }
            .map { (index, step) -> beforePlan(step, steps.take(index)) }

        return rewrites + steps.filter { it.kind != ActionKind.REWRITE_NOTE }
    }

    private fun beforePlan(step: ActionStep, before: List<ActionStep>): ActionStep = step.copy(
        notes = step.notes.map { PlanPaths.originOf(it, before).path }
    )
}
