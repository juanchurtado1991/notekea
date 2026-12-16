package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionStep
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.change.ProposeTool

/**
 * The changes of a card still waiting that the one replacing it lacks, told once: "márcalo también en la lista" after
 * a card that finished Sapiens and rated it 5 made one with no rating (practice 13, 2026-12-15). The model says
 * whether the newest message takes them back.
 */
internal object WaitingChanges {
    /** What the model is told when [call] proposes without a change the card before it held, else null. */
    fun heldOf(call: ToolCall, state: TurnState): String? {
        if (call.name != ProposeTool.NAME) return null

        val (kept, lost) = state
            .context
            .waiting
            .filter {
                it.kind in KINDS
            }
            .partition { isIn(step = it, state = state) }

        // None of them kept is another request, or the card put right.
        val isHeld =
            kept.isNotEmpty() &&
                lost.isNotEmpty() &&
                state.told.add(element = LOST)

        if (!isHeld) return null

        return "(Not done: the card this one replaces also holds ${lost.joinToString(separator = "; ") { saidOf(it) }}. " +
            "Add it too, unless the newest message takes it back; then call ${ProposeTool.NAME}.)"
    }

    // Whether the proposal holds a change like [step]: of its kind, its note and its property, whatever it writes.
    private fun isIn(step: ActionStep, state: TurnState): Boolean = state
        .turn
        .work
        .changes
        .any { change ->
            val named = change.notes + listOfNotNull(change[ActionField.NOTE])
            val notes = named.mapNotNull { state.turn.noteNamed(name = it) }

            change.kind == step.kind &&
                notes.containsAll(elements = step.notes) &&
                change[ActionField.PROPERTY].equals(other = step.property, ignoreCase = true)
        }

    private fun saidOf(step: ActionStep): String = listOfNotNull(
        "${step.kind.written} ${step.notes.joinToString { it.bare() }}",
        step.property,
        step.value ?: step.tag ?: step.text,
        step.due
    ).joinToString()

    // The changes that say what they do in a line; a note written, moved or trashed is asked by its own message.
    private val KINDS = setOf(
        ActionKind.SET_PROPERTY,
        ActionKind.ADD_TAG,
        ActionKind.ADD_TASK,
        ActionKind.COMPLETE_TASK,
        ActionKind.APPEND_TEXT
    )

    private const val LOST = "waiting changes lost"
}
