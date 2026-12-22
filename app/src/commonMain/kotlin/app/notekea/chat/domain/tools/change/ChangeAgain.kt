package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext

/**
 * A change made again: text appended again, held each time; a second new note, a new note over its source, or one
 * written from the note an organizing turn means, held once.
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
            step,
            context,
            tool,
            earlier
        ) ?: SecondNewNote.heldOf(
            step,
            context,
            tool,
            earlier
        ) ?: WrittenOverItself.heldOf(step, context, tool)
            ?: NewNoteOfTarget.heldOf(step, context, tool)
    }
}
