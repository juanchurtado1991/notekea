package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.loop.TurnSetup
import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolRegistry
import app.notekea.chat.domain.tool.change.ProposeTool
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
            task = TASK,
            context = ActionContext(today = "2026-12-13"),
            system = "",
            tools = ToolRegistry(tools = listOf(ProposeTool())),
            turn = TurnSetup.contextOf(
                task = TASK,
                vaultPath = VAULT,
                notes = emptyList(),
                today = "2026-12-13",
                remembered = emptyList(),
                openNote = null
            ),
            budget = ContextBudget(
                llmEngine = FakeLlmEngine(),
                tokens = TOKENS,
                fixed = "",
                replyTokens = 0
            ),
            frame = TaskFrame(
                targets = listOf(FrameTarget(note = ARE_PAS, entries = INGREDIENTS)),
                count = FrameCount.ONE,
                candidates = listOf(ARE_PAS)
            ),
            kind = WorkKind.WRITE
        )

        state.turn.work.change(step = step)
        return state
    }

    @Test
    fun `an entry left open holds back no cards of the note nor a chart, and holds back a changed line`() {
        val cards = PlannedStep(kind = ActionKind.MAKE_CARDS, notes = listOf(NOTE))

        val line = PlannedStep(
            kind = ActionKind.CHANGE_LINE,
            fields = mapOf(ActionField.TEXT to "3 cups of warm water", ActionField.LINE to "2"),
            notes = listOf(NOTE)
        )

        // Practice 18 (2026-12-15): a pie of the budget's rows asked which row to update.
        val chart = PlannedStep(kind = ActionKind.CREATE_CHART)

        val held = listOf(cards, line, chart).map { step ->
            UnsettledEnd.heldOf(
                call = ToolCall(name = ProposeTool.NAME, arguments = emptyMap()),
                state = stateOf(step = step),
                tool = ProposeTool()
            )
        }

        assertEquals(
            expected = listOf(false, true, false),
            actual = held.map { it != null }
        )
    }

    private companion object {
        const val TASK = "hazme tarjetas de estudio de la receta de arepas"
        const val NOTE = "Recipes/Arepas"
        const val TOKENS = 4_096
        val ARE_PAS = RelativePath(value = "Recipes/Arepas.md")
        val INGREDIENTS =
            listOf("2 cups of pre-cooked corn flour", "2½ cups of warm water", "1 teaspoon of salt")
    }
}
