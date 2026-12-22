package app.notekea.chat.domain.guards

import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.TurnState

/**
 * An answer about several notes, or every one a condition picks, with some unread or only outlined
 * (`docs/agent-frame.md`): "which of my two budgets is larger?" answered from one. Held once, told which.
 */
internal object SeveralUnread {
    fun heldOf(state: TurnState): String? {
        val frame = state.frame ?: return null
        if (!frame.isSeveral) return null

        val reads = state.turn.reads
        val read = reads.read.toSet()

        val unread = frame.notes.filterNot {
            it in read
        }

        // Every one a condition picks: only the notes it outlined while finding them, whose headings say not what
        // they hold, and never as notes the task means.
        return when {
            frame.count == FrameCount.SEVERAL && unread.isNotEmpty() -> {
                "(Not done: the task means each of ${frame.notes.joinToString { it.bare() }}, and you have not " +
                    "read ${unread.joinToString { it.bare() }}. Read it, then answer from all of them.)"
            }

            frame.count == FrameCount.EVERY && reads.glanced.isNotEmpty() -> {
                "(Not done: you only outlined ${reads.glanced.joinToString { it.bare() }}: its headings say not " +
                    "what it holds. Read each the task means, then answer.)"
            }

            else -> {
                null
            }
        }
    }
}
