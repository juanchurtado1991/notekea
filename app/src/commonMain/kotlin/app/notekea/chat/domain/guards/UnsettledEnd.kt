package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.WorkKind

/**
 * An end made where the task's frame is open (`docs/agent-frame.md`): the task means one note, or one entry of a
 * note, and its words fit several. Held back once, and the next call may only ask the person which; an end that
 * covers them all is a guess too, as the task means one ("Laura's phone" answered with both Lauras' phones).
 */
internal object UnsettledEnd {
    /** What the model is told when the turn ends without asking what the frame left open, else null. */
    fun heldOf(state: TurnState): String? {
        val frame = state.frame?.takeIf { it.isOpen } ?: return null
        // Entries left open hold back no proposal whose every change is to the note as a whole: giving Begoña's note
        // a phone property asks about none of her entries; nor does a new note or chart where the work is writing one,
        // which changes none of them (a pie of the budget's four rows asked which to update, practice 18, 2026-12-15).
        val isWholeNote = frame.openNotes.isEmpty() && isOnNote(state = state)
        if (isWholeNote) return null

        val what = if (frame.openNotes.isNotEmpty()) "notes" else "entries"

        return "(Not done: the task means one of ${frame.options.size} $what and does not say which: " +
            "${frame.options.joinToString(separator = "; ")}. Ask the person with ask_user, these as the options.)"
    }

    // Whether the proposal holds changes, every one of them to a note as a whole or a new file.
    private fun isOnNote(state: TurnState): Boolean {
        val changes = state.turn.work.changes
        val newFiles = if (state.kind == WorkKind.WRITE) NEW_FILES else emptySet()
        return changes.isNotEmpty() && changes.all { it.kind.isOnNote || it.kind in newFiles }
    }

    /** Whether the next call may only be ask_user: the turn was held back for a question it must ask. */
    fun mustAsk(state: TurnState): Boolean = MUST_ASK in state.told

    const val MUST_ASK = "must ask"

    private val NEW_FILES =
        setOf(ActionKind.CREATE_NOTE, ActionKind.WRITE_FROM_NOTES, ActionKind.CREATE_CHART)
}
