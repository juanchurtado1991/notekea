package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.turn.TurnSetup
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 16 on the 12B at 4 bits (batch 17t, 2026-12-13): "hazme tarjetas de estudio de la receta de arepas" framed
 * as one entry of three ingredients; the cards proposed were held back and the model asked which ingredient to
 * change. Cards study the note whole: an entry left open holds back no cards, and still holds back a changed line.
 */
class UnsettledEndTest {
    private fun stateOf(step: PlannedStep): TurnState {
        val state = TurnState(
            TASK,
            ActionContext("2026-12-13"),
            "",
            ToolRegistry(listOf(ProposeTool())),
            TurnSetup.contextOf(
                TASK,
                VAULT,
                emptyList(),
                "2026-12-13",
                emptyList(),
                null
            ),
            ContextBudget(
                FakeLlmEngine(),
                TOKENS,
                "",
                0
            ),
            frame = TaskFrame(
                listOf(FrameTarget(ARE_PAS, INGREDIENTS)),
                FrameCount.ONE,
                listOf(ARE_PAS)
            ),
            kind = WorkKind.WRITE
        )

        state.turn.work.change(step)
        return state
    }

    @Test
    fun `an entry left open holds back no cards of the note nor a chart, and holds back a changed line`() {
        val cards = PlannedStep(ActionKind.MAKE_CARDS, notes = listOf(NOTE))

        val line = PlannedStep(
            ActionKind.CHANGE_LINE,
            mapOf(ActionField.TEXT to "3 cups of warm water", ActionField.LINE to "2"),
            listOf(NOTE)
        )

        // Practice 18 (2026-12-15): a pie of the budget's rows asked which row to update.
        val chart = PlannedStep(ActionKind.CREATE_CHART)

        val held = listOf(cards, line, chart).map { step ->
            UnsettledEnd.heldOf(stateOf(step))
        }

        assertEquals(
            listOf(false, true, false),
            held.map { it != null }
        )
    }

    private companion object {
        const val TASK = "hazme tarjetas de estudio de la receta de arepas"
        const val NOTE = "Recipes/Arepas"
        const val TOKENS = 4_096
        val ARE_PAS = RelativePath("Recipes/Arepas.md")
        val INGREDIENTS = listOf("2 cups of pre-cooked corn flour", "2½ cups of warm water", "1 teaspoon of salt")
    }
}
