package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.TurnState

/**
 * An answer given while notes about the same topic as the ones read, that write the task's words, are still unread
 * (`docs/agent-loop.md`, "Figures and topics"): "papá is not allergic to anything", with his penicillin allergy in the
 * care plan. Held back once, the model told to read them first.
 */
internal object TopicUnread {
    fun heldOf(state: TurnState): String? {
        // A namesake the answer must leave out is not read for it (`FrameChoice`).
        val related = state.turn.reads.related - FrameChoice.namesakesOf(state).toSet()
        if (related.isEmpty()) return null

        return "(Not done: ${related.joinToString { it.bare() }} ${if (related.size == 1) "is" else "are"} about " +
            "the same topic as what you read and write the task's words, and you have not read " +
            "${if (related.size == 1) "it" else "them"}. Read before you answer, above all before saying the notes " +
            "do not hold something.)"
    }
}
