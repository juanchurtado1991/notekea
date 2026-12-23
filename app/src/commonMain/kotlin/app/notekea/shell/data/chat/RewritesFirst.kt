package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlanPaths
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * Orders a plan's steps so its rewrites go first, each on the note where it is before the plan: a rewrite is made for
 * the card from the note as it was then. The others change the note written again, so nothing they write is lost, and a
 * note that is not as the card's was changed by the person. One of a note the plan makes stays after it is made.
 */
internal object RewritesFirst {
    fun ordered(steps: List<ActionStep>, notes: Collection<NoteEntry>): List<ActionStep> {
        val (rewrites, others) = steps
            .withIndex()
            .partition { (index, step) ->
                step.kind == ActionKind.REWRITE_NOTE && step.notes.none { isMade(it, steps.take(index), notes) }
            }

        return rewrites.map { (index, step) -> beforePlan(step, steps.take(index)) } + others.map { it.value }
    }

    private fun isMade(note: RelativePath, before: List<ActionStep>, notes: Collection<NoteEntry>): Boolean =
        PlanPaths.originOf(note, before).maker != null && PlanPaths.noteAt(note, before, notes) == null

    private fun beforePlan(step: ActionStep, before: List<ActionStep>): ActionStep = step.copy(
        notes = step.notes.map { PlanPaths.originOf(it, before).path }
    )
}
