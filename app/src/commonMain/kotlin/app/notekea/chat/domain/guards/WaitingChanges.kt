package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.turn.TurnState

/**
 * The changes of a card still waiting that the one replacing it lacks, told once: "márcalo también en la lista"
 * after a card that rated a book must not drop the rating. The model says whether the newest message takes them back.
 */
internal object WaitingChanges {
    /** What the model is told when the turn proposes without a change the card before it held, else null. */
    fun heldOf(state: TurnState): String? {
        val changes = state.turn.work.changes
            .map { Said.of(it, state) }

        val asked = state.context.waiting.filter {
            it.kind in KINDS
        }

        // One written otherwise stands for the one it puts right: lost is what neither the proposal says nor a change
        // of its kind to its note takes the place of.
        val lost = asked
            .groupBy { Said.of(it).place }
            .flatMap { (place, steps) ->
                val there = changes.filter { it.place == place }

                val missing = steps.filter {
                    Said.of(step = it) !in there
                }

                val corrected = there.count { said ->
                    steps.none {
                        Said.of(step = it) == said
                    }
                }

                missing.drop(corrected)
            }

        if (lost.isEmpty()) return null

        return "(Not done: the card this one replaces also holds ${lost.joinToString(
            "; "
        ) { saidOf(it) }}. " +
            "Add it too, unless the newest message takes it back; then call ${ProposeTool.NAME}.)"
    }

    // Where a change goes (its kind, notes and property) and what it writes there, a property's value aside: rated 4
    // in place of 5 is the same change put right.
    private data class Said(
        val place: List<String>,
        val text: String
    ) {
        companion object {
            fun of(step: ActionStep): Said = Said(
                placeOf(
                    step.kind,
                    step.notes.map { it.value },
                    step.property
                ),
                (step.tag ?: step.text ?: step.line).orEmpty().trim()
            )

            fun of(change: PlannedStep, state: TurnState): Said {
                val named = change.notes + listOfNotNull(change[ActionField.NOTE])
                val written = listOf(ActionField.TAG, ActionField.TEXT, ActionField.LINE)

                return Said(
                    placeOf(
                        change.kind,
                        named.mapNotNull { state.turn.noteNamed(it)?.value },
                        change[ActionField.PROPERTY]
                    ),
                    written
                        .firstNotNullOfOrNull {
                            change[it]
                        }.orEmpty()
                )
            }

            private fun placeOf(
                kind: ActionKind,
                notes: List<String>,
                property: String?
            ): List<String> = listOf(kind.written, property.orEmpty().lowercase()) + notes.distinct().sorted()
        }
    }

    private fun saidOf(step: ActionStep): String = listOfNotNull(
        "${step.kind.written} ${step.notes.joinToString { it.bare() }}",
        step.property,
        step.value ?: step.tag ?: step.text ?: step.line,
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
}
