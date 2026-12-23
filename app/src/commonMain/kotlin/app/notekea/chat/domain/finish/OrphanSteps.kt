package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlanPaths
import app.notekea.core.notes.domain.NoteEntry

/**
 * A change of a note that neither the vault holds nor a change written before it makes: left out with the change
 * that would have made it, so "a summary, and a link to it in Home" never links a note left out.
 */
internal object OrphanSteps {
    fun isOrphan(
        step: ActionStep,
        notes: Collection<NoteEntry>,
        composed: List<ActionStep>
    ): Boolean {
        // The memory is no note of the turn's, and is made when missing.
        if (step.kind.isMemory) return false

        // A chart is among no notes: whether the vault holds it is not known here.
        return step.needed.filterNot { it.isChart }.any { path ->
            val isMade = PlanPaths.originOf(path, composed).maker != null
            !isMade && PlanPaths.noteAt(path, composed, notes) == null
        }
    }
}
