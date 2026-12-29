package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlanPaths
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.notes.domain.RelativePath

/**
 * What an option the person chose stands for: a [note], or one [entry] of it; for an [item] alone when it was asked of
 * one of several added.
 */
data class Chosen(val note: RelativePath, val entry: FrameEntry? = null, val item: String? = null) {
    /** The same thing once [steps] are done: its note where they moved it, its line as they wrote it. */
    fun after(steps: List<ActionStep>): Chosen = steps.fold(this) { now, step ->
        val entry = now.entry
        val isThere = entry != null && now.note in step.notes
        val left = if (isThere) LinePlace.after(entry, step.kind, step.line, step.text, step.section) else entry
        now.copy(note = PlanPaths.endOf(now.note, listOf(step)), entry = left)
    }
}
