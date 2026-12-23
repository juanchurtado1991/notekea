package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlanPaths

/**
 * Orders a plan's steps so its rewrites go first, each on the note where it is before the plan: a rewrite is made for
 * the card from the note as it was then. The others change the note written again, so nothing they write is lost, and a
 * note that is not as the card's was changed by the person.
 */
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
