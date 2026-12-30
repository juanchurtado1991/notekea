package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.turn.TurnState

internal object FrameChoice {
    fun changedOf(call: ToolCall, state: TurnState): String? {
        if (call.name == ChangeTools.writeNote.name) return null
        val (frame, meant) = meantUnguessed(state) ?: return null

        val named = (listOf(call.text(NOTE)) + call.list(NOTES))
            .filter { it.isNotEmpty() }
            .mapNotNull { state.turn.noteNamed(it) }

        val isOther = named.any { it in frame.others } && meant !in named
        if (!isOther) return null

        return "(Not added: the task means ${meant.bare()}. Use that note, unless the task itself says another.)"
    }

    fun unreadOf(state: TurnState): RelativePath? {
        val (frame, meant) = meantUnguessed(state) ?: return null
        val reads = state.turn.reads
        return meant.takeIf { it !in reads.opened && frame.others.any { other -> other in reads.read } }
    }

    private fun meantUnguessed(state: TurnState): Pair<TaskFrame, RelativePath>? {
        val frame = state.frame?.takeIf { !it.isGuessed } ?: return null

        return frame.meant?.let {
            frame to it
        }
    }

    private const val NOTE = "note"
    private const val NOTES = "notes"
}
