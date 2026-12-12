package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.frame.FrameCount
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

        val unread = frame.notes.filterNot {
            it in read
        }

        // Every one a condition picks: only the notes it outlined while finding them, whose headings say not what
        // they hold (third suite 26, 2026-12-12), and never as notes the task means.
        val held = when {
            frame.count == FrameCount.SEVERAL && unread.isNotEmpty() ->
                "(Not done: the task means each of ${frame.notes.joinToString { it.bare() }}, and you have not " +
                    "read ${unread.joinToString { it.bare() }}. Read it, then answer from all of them.)"

            frame.count == FrameCount.EVERY && reads.glanced.isNotEmpty() ->
                "(Not done: you only outlined ${reads.glanced.joinToString { it.bare() }}: its headings say not " +
                    "what it holds. Read each the task means, then answer.)"

            else -> null
        }

        return held?.takeIf { state.told.add(element = TOLD) }
    }

    private const val TOLD = "several unread"
}
