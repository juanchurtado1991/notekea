package app.notekea.chat.domain.guards

import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.notes.domain.RelativePath

/**
 * A turn that goes against the one note its frame says the task means: a change to another note it was shown, or an
 * answer from another one with the note meant unread. Held back once each, as the task's words, the memory or
 * the person settled it; never a frame that is the model's guess ([TaskFrame.isGuessed]).
 */
internal object FrameChoice {
    /** A change to another note. A new note changes none: the ones its call names are what it is written from. */
    fun changedOf(call: ToolCall, state: TurnState): String? {
        if (call.name == ChangeTools.writeNote.name) return null
        val (frame, meant) = settledOf(state) ?: return null

        val named = (listOf(call.text(NOTE)) + call.list(NOTES))
            .filter { it.isNotEmpty() }
            .mapNotNull { state.turn.noteNamed(it) }

        val isOther = named.any { it in frame.others } && meant !in named
        if (!isOther) return null

        return "(Not added: the task means ${meant.bare()}. Use that note, unless the task itself says another.)"
    }

    /** The note the task means, when it is unread and another was read. */
    fun unreadOf(state: TurnState): RelativePath? {
        val (frame, meant) = settledOf(state) ?: return null
        val reads = state.turn.reads
        return meant.takeIf { it !in reads.opened && frame.others.any { other -> other in reads.read } }
    }

    private fun settledOf(state: TurnState): Pair<TaskFrame, RelativePath>? {
        val frame = state.frame?.takeIf { !it.isGuessed } ?: return null

        return frame.meant?.let {
            frame to it
        }
    }

    private const val NOTE = "note"
    private const val NOTES = "notes"
}
