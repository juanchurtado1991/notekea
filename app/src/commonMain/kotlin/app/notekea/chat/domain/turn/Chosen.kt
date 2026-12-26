package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlanPaths
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.tools.change.PlannedLines
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.core.notes.domain.RelativePath

/** What an option the person chose stands for: a [note], or one [entry] of it. */
data class Chosen(val note: RelativePath, val entry: FrameEntry? = null) {
    /** The same thing once [steps] are done: its note where they moved it, its line as they wrote it. */
    fun after(steps: List<ActionStep>): Chosen = steps.fold(this) { now, step ->
        val left = if (now.note in step.notes) now.entry?.let { entryAfter(it, step) } else now.entry
        Chosen(PlanPaths.endOf(now.note, listOf(step)), left)
    }

    // The entry as [step] leaves it; null once it is taken out.
    private fun entryAfter(entry: FrameEntry, step: ActionStep): FrameEntry? {
        val isElsewhere = step.section != null && step.section != entry.section
        val isTicked = step.kind == ActionKind.COMPLETE_TASK && step.text?.trim() == LineEdit.textOf(entry.line)
        val isWritten = step.line?.trim() == entry.line

        return when {
            isElsewhere -> {
                entry
            }

            isTicked -> {
                entry.copy(PlannedLines.ticked(entry.line))
            }

            isWritten && step.kind == ActionKind.CHANGE_LINE -> {
                entry.copy(LineEdit.written(entry.line, step.text.orEmpty()).trim())
            }

            isWritten && step.kind == ActionKind.REMOVE_LINE -> {
                null
            }

            else -> {
                entry
            }
        }
    }
}
