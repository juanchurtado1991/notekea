package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlanPaths
import app.notekea.core.notes.domain.NoteEntry

internal object OrphanSteps {
    fun isOrphan(
        step: ActionStep,
        notes: Collection<NoteEntry>,
        composed: List<ActionStep>
    ): Boolean {
        if (step.kind.isMemory) return false

        return step.needed.filterNot { it.isChart }.any { path ->
            val isMade = PlanPaths.originOf(path, composed).maker != null
            !isMade && PlanPaths.noteAt(path, composed, notes) == null
        }
    }
}
