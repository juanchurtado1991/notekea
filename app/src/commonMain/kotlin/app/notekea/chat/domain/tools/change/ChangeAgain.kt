package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext

/**
 * A change made again: text appended again, held each time; and held once, a second new note for one, a new note
 * over the note it is written from, or a new note written from the note an organizing turn means.
 */
internal object ChangeAgain {
    /** What [tool] says instead of adding [step], an [earlier] change put right or one beside it, else null. */
    suspend fun heldOf(
        step: PlannedStep,
        context: ToolContext,
        tool: String,
        earlier: PlannedStep?
    ): String? {
        // Text appended again is held each time; the others one after the other, each once, and a hold not given
        // keeps its warning for the call after.
        return AppendedAgain.heldOf(
            step = step,
            context = context,
            tool = tool,
            earlier = earlier
        ) ?: SecondNewNote.heldOf(
            step = step,
            context = context,
            tool = tool,
            earlier = earlier
        ) ?: WrittenOverItself.heldOf(step = step, context = context, tool = tool)
            ?: NewNoteOfTarget.heldOf(step = step, context = context, tool = tool)
    }
}
