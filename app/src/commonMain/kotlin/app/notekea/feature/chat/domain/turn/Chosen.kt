package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlanPaths
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.writing.LinePlace

data class Chosen(val note: RelativePath, val entry: FrameEntry? = null, val item: String? = null) {
    fun after(steps: List<ActionStep>): Chosen = steps.fold(this) { now, step ->
        val entry = now.entry
        val isThere = entry != null && now.note in step.notes
        val left = if (isThere) LinePlace.after(entry, step.kind, step.line, step.text, step.section) else entry
        now.copy(note = PlanPaths.endOf(now.note, listOf(step)), entry = left)
    }
}
