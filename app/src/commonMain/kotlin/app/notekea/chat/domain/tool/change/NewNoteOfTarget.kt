package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/**
 * A new note written from the one note an organizing turn means, held once: "ok ponle un total a la tabla" of Budget
 * 2026 wrote a note Budget Summary from it (held-out 2, batches 13 to 17g, 2026-12-13). What is asked goes in it.
 */
internal object NewNoteOfTarget {
    /** What [tool] says instead of adding [step], sent to the note the task means once; null for any other step. */
    fun heldOf(step: PlannedStep, context: ToolContext, tool: String): String? {
        val isWritten =
            step.kind == ActionKind.WRITE_FROM_NOTES && context.routed == WorkKind.ORGANIZE

        if (!isWritten) return null

        val frame = context.frame ?: return null
        val target = frame.meant?.takeIf { !frame.isGuessed } ?: return null

        // Written from it: a new note of the task's own, from nothing or from other notes, is not held.
        val isFromTarget = step.notes.any { name ->
            context.noteNamed(name = name) == target
        }

        val isHeld = isFromTarget && context.work.warn(about = WARNED)
        if (!isHeld) return null

        val named = step[ActionField.TITLE].orEmpty()
        val title = if (named.isBlank()) "" else " \"$named\""

        return "$tool: not added yet. The request changes ${target.bare()}, which is there: add what it asks to " +
            "it with append, or change one line of it with change_line. If it asks for a new note$title, " +
            "call $tool again with it."
    }

    private const val WARNED = "new note of the target"
}
