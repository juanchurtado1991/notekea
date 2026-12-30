package app.notekea.feature.chat.domain.guards

import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.turn.TurnState

internal object WaitingChanges {
    fun heldOf(state: TurnState): String? {
        val changes = state.turn.work.changes
            .map { Said.of(it, state) }

        val asked = state.context.waiting.filter {
            it.kind in KINDS
        }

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

        return "(Not done: the card this one replaces also holds ${lost.joinToString("; ") { saidOf(it) }}. " +
            "Add it too, unless the newest message takes it back; then call ${ProposeTool.NAME}.)"
    }

    private data class Said(val place: List<String>, val text: String) {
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

    private val KINDS = setOf(
        ActionKind.SET_PROPERTY,
        ActionKind.ADD_TAG,
        ActionKind.ADD_TASK,
        ActionKind.COMPLETE_TASK,
        ActionKind.APPEND_TEXT
    )
}
