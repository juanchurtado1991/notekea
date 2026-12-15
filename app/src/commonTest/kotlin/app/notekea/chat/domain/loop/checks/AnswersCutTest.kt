package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.loop.TurnSetup
import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolRegistry
import app.notekea.chat.domain.tool.work.AskUserTool
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out 19, batch 21d: "borra todo el diario" offered six notes and then all of them, and the person was shown the
 * first four. A question with too many answers is held back once; one whose answers fit is asked.
 */
class AnswersCutTest {
    private fun stateOf(): TurnState = TurnState(
        task = TASK,
        context = ActionContext(today = "2026-12-13"),
        system = "",
        tools = ToolRegistry(tools = listOf(AskUserTool())),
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
        )
    )

    private fun asked(answers: Int) = ToolCall(
        name = AskUserTool.NAME,
        arguments = mapOf(
            AskUserTool.QUESTION to "Which notes?",
            AskUserTool.OPTIONS to (1..answers).joinToString(separator = "\n") { "Note $it" }
        )
    )

    @Test
    fun `a question with more answers than are shown is held back once`() {
        val state = stateOf()

        val held = listOf(
            TurnChecks.heldOf(call = asked(answers = 7), state = state, tool = AskUserTool()),
            TurnChecks.heldOf(call = asked(answers = 7), state = state, tool = AskUserTool()),
            TurnChecks.heldOf(call = asked(answers = 4), state = stateOf(), tool = AskUserTool())
        )

        assertEquals(
            expected = listOf(true, false, false),
            actual = held.map { it != null }
        )
    }

    private companion object {
        const val TASK = "borra todo el diario"
        const val TOKENS = 4_096
    }
}
