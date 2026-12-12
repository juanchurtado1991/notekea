package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/**
 * A second new note where the task's frame says it means one, held once with the first named: the same note titled
 * again ("Meeting: Call with Marta", then "Call with Marta"), and both were made (batch 13, 2026-12-12).
 */
internal object SecondNewNote {
    /**
     * What [tool] says when [step] makes a new note beside the one the proposal makes already, the task meaning one;
     * never when it puts right an [earlier] change, the same note written again.
     */
    fun heldOf(
        step: PlannedStep,
        context: ToolContext,
        tool: String,
        earlier: PlannedStep?
    ): String? {
        val isOne = context.frame?.count == FrameCount.ONE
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

        return "$tool: not added yet. The task asks for one note, and the proposal makes \"$first\" already. To " +
            "write that note, call $tool with its title \"$first\"; if the task asks for another note too, call " +
            "$tool again."
    }

    private val NOTES = setOf(ActionKind.CREATE_NOTE, ActionKind.WRITE_FROM_NOTES)
    private const val WARNED = "second new note"
}
