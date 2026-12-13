package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/**
 * A new note where the turn organizes the one note it means, held once: "ok ponle un total a la tabla" of Budget 2026
 * wrote a note Budget Summary from it (held-out 2, batches 13 to 17g, 2026-12-13). What is asked goes in that note.
 */
internal object NewNoteOfTarget {
    /** What [tool] says instead of adding [step], sent to the note the task means once; null for any other step. */
    fun heldOf(step: PlannedStep, context: ToolContext, tool: String): String? {
        val isNew = step.kind == ActionKind.WRITE_FROM_NOTES || step.kind == ActionKind.CREATE_NOTE
        val isOrganized = isNew && context.routed == WorkKind.ORGANIZE
        if (!isOrganized) return null

        val frame = context.frame?.takeIf { it.count == FrameCount.ONE } ?: return null

        val named = frame.targets.singleOrNull()?.takeIf { !it.isGuessed }
        val target = named?.note ?: return null

        val isThere = context.notes.any { it.file.path == target }

        // A new note written from other notes than the one the task means is a note of its own.
        val isFromTarget = step.notes.isEmpty() || step.notes.any { name ->
            context.noteNamed(name = name) == target
        }

        val isHeld =
            isThere &&
                isFromTarget &&
                context.work.warn(about = WARNED)

        if (!isHeld) return null

        return "$tool: not added yet. The request changes ${target.bare()}, which is there: add what it asks to " +
            "it with append, or change one line of it with change_line. If it asks for a new note, call $tool again."
    }

    private const val WARNED = "new note of the target"
}
