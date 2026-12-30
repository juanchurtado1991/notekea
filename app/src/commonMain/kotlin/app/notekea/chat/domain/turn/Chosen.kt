package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlanPaths
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.writing.LinePlace
import app.notekea.core.notes.domain.RelativePath

data class Chosen(val note: RelativePath, val entry: FrameEntry? = null, val item: String? = null) {
    fun after(steps: List<ActionStep>): Chosen = steps.fold(this) { now, step ->
        val entry = now.entry
        val isThere = entry != null && now.note in step.notes
        val left = if (isThere) LinePlace.after(entry, step.kind, step.line, step.text, step.section) else entry
        now.copy(note = PlanPaths.endOf(now.note, listOf(step)), entry = left)
    }
}
