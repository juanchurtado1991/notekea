package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.frame.entriesOf
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** An entry left open holds back a turn that changes one of those open or nothing, and no other change. */
class UnsettledEndTest {
    private fun stateOf(step: PlannedStep, asked: AskedChange = AskedChange.EDIT_TEXT): TurnState {
        val state = RulesOfApp.stateOf(
            TASK,
            listOf(ProposeTool()),
            frame = TaskFrame(
                listOf(FrameTarget(ARE_PAS, INGREDIENTS)),
                FrameCount.ONE,
                listOf(ARE_PAS)
            ),
            kind = WorkKind.WRITE,
            reading = Asked("", setOf(asked)),
            today = "2026-12-13"
        )

        state.turn.work.change(step)
        return state
    }

    @Test
    fun `an entry left open holds back no cards of the note nor a chart, and holds back a changed line`() {
        val cards = PlannedStep(ActionKind.MAKE_CARDS, notes = listOf(NOTE))

        val line = PlannedStep(
            ActionKind.CHANGE_LINE,
            mapOf(ActionField.TEXT to "3 cups of warm water", ActionField.LINE to "2½ cups of warm water"),
            listOf(NOTE)
        )

        // Practice 18 (2026-12-15): a pie of the budget's rows asked which row to update.
        val chart = PlannedStep(ActionKind.CREATE_CHART)

        val held = listOf(cards, line, chart).map { step ->
            UnsettledEnd.isOf(stateOf(step))
        }

        assertEquals(
            listOf(false, true, false),
            held
        )
    }

    // The measurement of 2026-12-25: a row added, and a heading renamed, asked which of the rows and tasks.
    @Test
    fun `what is asked to add and a line that is no entry ask nothing, and any other end does`() {
        val row = PlannedStep(ActionKind.APPEND_TEXT, mapOf(ActionField.TEXT to "1 cup of milk"), listOf(NOTE))
        val heading = mapOf(ActionField.LINE to "## Water", ActionField.TEXT to "## Agua")
        val renamed = PlannedStep(ActionKind.CHANGE_LINE, heading, listOf(NOTE))
        val taken = PlannedStep(ActionKind.REMOVE_LINE, mapOf(ActionField.LINE to "1 teaspoon of salt"), listOf(NOTE))
        val none = stateOf(row).also { state -> state.turn.work.remove { true } }

        val ends = listOf(stateOf(row, AskedChange.ADD_TEXT), stateOf(row), stateOf(renamed), stateOf(taken), none)

        assertEquals(
            listOf(false, true, false, true, true),
            ends.map { UnsettledEnd.isOf(it) }
        )
    }

    private companion object {
        const val TASK = "hazme tarjetas de estudio de la receta de arepas"
        const val NOTE = "Recipes/Arepas"
        val ARE_PAS = RelativePath("Recipes/Arepas.md")
        val INGREDIENTS = entriesOf("2 cups of pre-cooked corn flour", "2½ cups of warm water", "1 teaspoon of salt")
    }
}
