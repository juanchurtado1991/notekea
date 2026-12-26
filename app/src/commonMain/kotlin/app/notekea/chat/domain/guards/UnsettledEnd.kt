package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.WorkKind

/** An end made where the task means one entry of a note and its words fit several: the person is asked which. */
internal object UnsettledEnd {
    /**
     * Whether the turn of [state] may not end before the person says which entry. Changes to the note as a whole need
     * no choice (a phone property on Begoña's note), nor does a new note or chart where the work is writing one, which
     * changes none of them (a pie of the budget's four rows).
     */
    fun isOf(state: TurnState): Boolean {
        val hasOpen = state.frame
            ?.openEntries
            .orEmpty()
            .isNotEmpty()

        return hasOpen && !isOnNote(state)
    }

    // Whether the turn holds changes, every one of them to a note as a whole or a new file.
    private fun isOnNote(state: TurnState): Boolean {
        val changes = state.turn.work.changes
        val newFiles = if (state.kind == WorkKind.WRITE) ActionKind.ONE_NEW_FILE else emptySet()
        return changes.isNotEmpty() && changes.all { it.kind.isOnNote || it.kind in newFiles }
    }
}
