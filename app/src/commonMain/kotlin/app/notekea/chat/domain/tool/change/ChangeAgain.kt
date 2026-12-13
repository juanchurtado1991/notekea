package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/**
 * A change made again, held once: a second new note for one, a new note over the note it is written from, or a new
 * note written from the note an organizing turn means.
 */
internal object ChangeAgain {
    /** What [tool] says instead of adding [step], an [earlier] change put right or one beside it, else null. */
    fun heldOf(
        step: PlannedStep,
        context: ToolContext,
        tool: String,
        earlier: PlannedStep?
    ): String? {
        // One after the other: each holds once, and a hold not given keeps its warning for the call after.
        return SecondNewNote.heldOf(
            step = step,
            context = context,
            tool = tool,
            earlier = earlier
        ) ?: WrittenOverItself.heldOf(step = step, context = context, tool = tool)
            ?: NewNoteOfTarget.heldOf(step = step, context = context, tool = tool)
    }
}
