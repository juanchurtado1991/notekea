package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/**
 * A change made again, held once: a chart drawn again without ideas, a second new note for one, or a new note over
 * the note it is written from.
 */
internal object ChangeAgain {
    /** What [tool] says instead of adding [step], an [earlier] change put right or one beside it, else null. */
    fun heldOf(
        step: PlannedStep,
        context: ToolContext,
        tool: String,
        earlier: PlannedStep?
    ): String? {
        val dropped = DroppedIdeas.heldOf(
            step = step,
            context = context,
            tool = tool,
            earlier = earlier
        )

        val second = SecondNewNote.heldOf(
            step = step,
            context = context,
            tool = tool,
            earlier = earlier
        )

        val over = WrittenOverItself.heldOf(step = step, context = context, tool = tool)
        return dropped ?: second ?: over
    }
}
