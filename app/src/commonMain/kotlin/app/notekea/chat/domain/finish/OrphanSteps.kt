package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.notes.domain.NoteEntry

/**
 * A change of a note that neither the vault holds nor a change written before it makes: left out with the change
 * that would have made it, so "a summary, and a link to it in Home" never links a note left out (review, 2026-12-07).
 */
internal object OrphanSteps {
    fun isOrphan(
        step: ActionStep,
        notes: Collection<NoteEntry>,
        composed: List<ActionStep>
    ): Boolean {
        val made = composed.flatMap { it.content }.map { it.path }

        return step.notes.any { path ->
            notes.none { it.file.path == path } && path !in made
        }
    }
}
