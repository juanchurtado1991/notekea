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
    /** A change to another note; those a new note is written from are not changed. */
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

    /**
     * An answer from another note the task's words were shown with: "Tomás from the chess club" answered with the
     * phone of the first Tomás read, or the budget's total given with the other budget's figures.
     */
    fun mixedOf(state: TurnState): String? {
        val (_, meant) = settledOf(state) ?: return null

        val others = namesakesOf(state = state).filter {
            it in state.turn.reads.read
        }

        if (others.isEmpty()) return null

        return "(Not done: the task means ${meant.bare()}. Answer from it alone: leave " +
            "${others.joinToString { it.bare() }} out of the answer, its figures included.)"
    }

    /** The notes of the meant one's name that the task does not mean: left out of the answer, so never to be read. */
    fun namesakesOf(state: TurnState): List<RelativePath> {
        val (frame, meant) = settledOf(state) ?: return emptyList()
        return frame.others.filter { it.nameWithoutExtension == meant.nameWithoutExtension }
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
