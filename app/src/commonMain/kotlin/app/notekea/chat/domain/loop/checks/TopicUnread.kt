package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.work.AnswerTool

/**
 * An answer given while notes about the same topic as the ones read, that write the task's words, are still unread
 * (`docs/agent-figures.md`): "papá is not allergic to anything", with his penicillin allergy in the care plan. Held
 * back once, the model told to read them first.
 */
internal object TopicUnread {
    fun heldOf(state: TurnState): String? {
        // A namesake the answer must leave out is not read for it (`FrameChoice`).
        val related = state.turn.reads.related - FrameChoice.namesakesOf(state = state).toSet()
        if (related.isEmpty()) return null

        return "(Not done: ${related.joinToString { it.bare() }} ${if (related.size == 1) "is" else "are"} about " +
            "the same topic as what you read and write the task's words, and you have not read " +
            "${if (related.size == 1) "it" else "them"}. Read before you answer, above all before saying the notes " +
            "do not hold something.)"
    }
}
