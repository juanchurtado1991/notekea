package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.work.AnswerTool

/**
 * An answer about several notes, or every one a condition picks, with some unread or only outlined
 * (`docs/agent-frame.md`): "which of my two budgets is larger?" answered from one. Held once, told which.
 */
internal object SeveralUnread {
    fun heldOf(call: ToolCall, state: TurnState): String? {
        val frame = state.frame ?: return null
        val isSeveral = call.name == AnswerTool.NAME && frame.isSeveral
        if (!isSeveral) return null

        val reads = state.turn.reads
        val read = reads.read.toSet()

        // The notes it means, and those it outlined while finding every one: their headings say not what they hold.
        val meant = (frame.notes + reads.glanced).distinct()

        val unread = meant.filterNot {
            it in read
        }

        val isHeld = unread.isNotEmpty() && state.told.add(element = TOLD)
        if (!isHeld) return null

        return "(Not done: the task means each of ${meant.joinToString { it.bare() }}, and you have not " +
            "read ${unread.joinToString { it.bare() }}. Read it, then answer from all of them.)"
    }

    private const val TOLD = "several unread"
}
