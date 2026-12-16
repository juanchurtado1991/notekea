package app.notekea.chat.domain.loop.checks

import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.loop.TurnSetup
import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.loop.rules.RulesOfApp
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolRegistry
import app.notekea.chat.domain.tool.words.SaidWords
import app.notekea.chat.domain.tool.words.WordsQuestions
import app.notekea.chat.domain.tool.work.AskUserTool
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A new batch written with no context (2026-12-13): "Where should I create the new note 'Focus'?" was asked of a
 * request that said what to write. Where a change goes is held back once; another question is asked.
 */
class PlaceAskedTest {
    private fun stateOf(where: String = ""): TurnState = TurnState(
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
            openNote = null,
            words = SaidWords(WordsQuestions.WHERE to listOf(where))
        ),
        budget = ContextBudget(
            llmEngine = FakeLlmEngine(),
            tokens = TOKENS,
            fixed = "",
            replyTokens = 0
        )
    )

    private fun asked(question: String) = ToolCall(
        name = AskUserTool.NAME,
        arguments = mapOf(AskUserTool.QUESTION to question)
    )

    private suspend fun heldOf(call: ToolCall, state: TurnState): String? =
        RulesOfApp.rules.heldOf(call = call, state = state, tool = AskUserTool())

    @Test
    fun `where a change goes is held back once, another question is asked`() = runTest {
        val state = stateOf(where = "Where")

        val created = asked(question = "Where should I create the new note 'Focus'?")
        val saved = asked(question = "¿Dónde guardo las tarjetas?")
        val first = asked(question = "Which book should go first?")

        val held = listOf(
            heldOf(call = created, state = state),
            heldOf(call = saved, state = state),
            heldOf(call = first, state = stateOf())
        )

        assertEquals(
            expected = listOf(true, false, false),
            actual = held.map { it != null }
        )
    }

    private companion object {
        const val TASK = "write a new note called Focus from my notes on focus time"
        const val TOKENS = 4_096
    }
}
