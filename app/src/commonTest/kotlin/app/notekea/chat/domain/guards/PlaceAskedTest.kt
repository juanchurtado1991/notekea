package app.notekea.chat.domain.guards

import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.TurnState
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A question asking where a change goes, of a request that says what to write, is held back once; another question is
 * asked.
 */
class PlaceAskedTest {
    private fun stateOf(where: String = ""): TurnState = RulesOfApp.stateOf(
        TASK,
        listOf(AskUserTool()),
        words = SaidWords(WordsQuestions.WHERE to listOf(where)),
        today = "2026-12-13"
    )

    private fun asked(question: String) = ToolCall(
        AskUserTool.NAME,
        mapOf(AskUserTool.QUESTION to question)
    )

    private suspend fun heldOf(call: ToolCall, state: TurnState): String? =
        RulesOfApp.rules.heldOf(call, state, AskUserTool())?.told

    @Test
    fun `where a change goes is held back once, another question is asked`() = runTest {
        val state = stateOf("Where")

        val created = asked("Where should I create the new note 'Focus'?")
        val saved = asked("¿Dónde guardo las tarjetas?")
        val first = asked("Which book should go first?")

        val held = listOf(
            heldOf(created, state),
            heldOf(saved, state),
            heldOf(first, stateOf())
        )

        assertEquals(
            listOf(true, false, false),
            held.map { it != null }
        )
    }

    private companion object {
        const val TASK = "write a new note called Focus from my notes on focus time"
    }
}
