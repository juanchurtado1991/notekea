package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.writing.LinePlace

/** An end made where the task means one entry of a note and its words fit several: the person is asked which. */
internal object UnsettledEnd {
    /**
     * Whether the turn of [state] may not end before the person says which entry: it changes one of those open, or
     * nothing yet. What is added, the note as a whole and any other line of it need no choice.
     */
    fun isOf(state: TurnState): Boolean {
        val open = state.frame?.openEntries.orEmpty()
        val changes = state.turn.work.changes
        return open.isNotEmpty() && (changes.isEmpty() || changes.any { step -> isOn(step, open.map { it.line }) })
    }

    // Whether [step] changes one of [lines]; a note written again changes them all.
    private fun isOn(step: PlannedStep, lines: List<String>): Boolean {
        val line = when (step.kind) {
            ActionKind.REWRITE_NOTE -> return true
            ActionKind.CHANGE_LINE, ActionKind.REMOVE_LINE -> step[ActionField.LINE]
            ActionKind.COMPLETE_TASK -> step[ActionField.TEXT]
            else -> null
        }

        return line != null && lines.any { LinePlace.isSame(it, line) }
    }
}
