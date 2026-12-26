package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.writing.LinePlace

/** An end made where the task means one entry of a note and its words fit several: the person is asked which. */
internal object UnsettledEnd {
    /**
     * Whether the turn of [state] may not end before the person says which entry: it changes one of those open, or
     * nothing yet. What the request asks to add, the note as a whole and any other line of it need no choice.
     */
    fun isOf(state: TurnState): Boolean {
        val entries = state.frame?.openEntries.orEmpty()
        val open = entries.map { it.line }
        val changes = state.turn.work.changes
        return open.isNotEmpty() && (changes.isEmpty() || changes.any { isOn(it, open, state) })
    }

    // Whether [step] changes one of [lines], as a note written again does; or adds one where none was asked for: a new
    // phone under the two there are, one of them to change.
    private fun isOn(step: PlannedStep, lines: List<String>, state: TurnState): Boolean {
        val line = when (step.kind) {
            ActionKind.REWRITE_NOTE -> return true
            ActionKind.APPEND_TEXT, ActionKind.ADD_TASK -> return ADDED.none { it in state.reading?.changes.orEmpty() }
            ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE -> step[ActionField.LINE]
            ActionKind.COMPLETE_TASK -> step[ActionField.TEXT]
            else -> null
        }

        return line != null && lines.any { LinePlace.isSame(it, line) }
    }

    private val ADDED = setOf(AskedChange.ADD_TEXT, AskedChange.ADD_TASK)
}
