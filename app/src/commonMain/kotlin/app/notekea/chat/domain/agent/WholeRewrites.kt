package app.notekea.chat.domain.agent

import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionStep
import app.notekea.chat.domain.plan.FoldedSteps
import app.notekea.core.notes.domain.RelativePath

/**
 * A note's whole rewrite on a card, written over the note as it was when the card was made: no change of the card goes
 * on the note before it, or Do it would take that change for one of the person's and write nothing (held-out 16,
 * 2026-12-17). The changes it takes in ([FoldedSteps]) leave the card; the others go on the note after it.
 */
internal object WholeRewrites {
    /** [steps] with the changes of a rewritten note that its rewrite does not take in moved after it. */
    fun ordered(steps: List<ActionStep>): List<ActionStep> {
        val ordered = mutableListOf<ActionStep>()

        steps.forEach { step ->
            val note = rewrittenOf(step = step)

            val held = ordered.filter { earlier ->
                val isOther = note != null && !FoldedSteps.isFolded(step = earlier, note = note)
                isOther && note in earlier.notes
            }

            ordered.removeAll(elements = held)
            ordered += step
            ordered += held
        }

        return ordered
    }

    /** [composed] with [written] after them, a rewrite in place of the changes of its note it took in. */
    fun added(composed: List<ActionStep>, written: ActionStep): List<ActionStep> {
        val note = rewrittenOf(step = written) ?: return composed + written
        return composed.filterNot { FoldedSteps.isFolded(step = it, note = note) } + written
    }

    private fun rewrittenOf(step: ActionStep): RelativePath? =
        step.notes.singleOrNull()?.takeIf { step.kind == ActionKind.REWRITE_NOTE }
}
