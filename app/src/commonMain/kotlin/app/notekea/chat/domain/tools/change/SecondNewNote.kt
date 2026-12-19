package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext

/**
 * A second new note where the task's frame says it is about one thing or none, held once with the first named: the
 * same note titled again ("Meeting: Call with Marta", then "Call with Marta"), and both were made (batch 13).
 */
internal object SecondNewNote {
    /**
     * What [tool] says when [step] makes a new note beside the one the proposal makes already, the task about one
     * thing or none; never when it puts right an [earlier] change, the same note written again.
     */
    fun heldOf(
        step: PlannedStep,
        context: ToolContext,
        tool: String,
        earlier: PlannedStep?
    ): String? {
        // A frame of several or every means several notes; with no frame, nothing is held.
        val isOne = context.frame?.isSeveral == false
        val isNewNote = earlier == null && step.kind in NOTES
        if (!isOne || !isNewNote) return null

        val first = context
            .work
            .changes
            .firstOrNull { change ->
                change.kind in NOTES
            }
            ?.get(ActionField.TITLE)
            ?: return null

        if (!context.work.warn(about = WARNED)) return null

        return "$tool: not added yet. The proposal makes the new note \"$first\" already. If this is that note, call " +
            "$tool with its title \"$first\"; if the task asks for another note too, call $tool again."
    }

    private val NOTES = setOf(ActionKind.CREATE_NOTE, ActionKind.WRITE_FROM_NOTES)
    private const val WARNED = "second new note"
}
