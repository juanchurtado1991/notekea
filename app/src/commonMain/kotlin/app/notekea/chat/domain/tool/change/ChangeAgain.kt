package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/** A change made again in the turn, held once: a chart drawn again without ideas, or a second new note for one. */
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

        return dropped ?: SecondNewNote.heldOf(
            step = step,
            context = context,
            tool = tool,
            earlier = earlier
        )
    }
}
