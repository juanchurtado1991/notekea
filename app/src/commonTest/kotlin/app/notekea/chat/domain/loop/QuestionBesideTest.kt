package app.notekea.chat.domain.loop

import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A question asked beside a change is answered. */
class QuestionBesideTest {
    // Which words of a message are a question is the model's to read; a test says it.
    private suspend fun isIn(
        task: String,
        question: String,
        kind: WorkKind = WorkKind.ORGANIZE
    ): Boolean = QuestionBeside.isIn(
        ToolContext(
            VAULT,
            emptyList(),
            TurnTask(task),
            null,
            routed = kind,
            words = SaidWords(WordsQuestions.QUESTION to listOf(question))
        )
    )

    // The review of 2026-12-28: one with no question mark was never looked for, and went unanswered.
    @Test
    fun `a question is looked for beside a change, marked as one or not`() = runTest {
        assertEquals(
            listOf(true, true, false, false),
            listOf(
                isIn("cuánta agua llevan? y cambia el reposo", "cuánta agua llevan?"),
                isIn("add milk to the list and tell me what else is on it", "tell me what else is on it"),
                isIn("ponle un total a la tabla", ""),
                isIn("cuánta agua llevan?", "cuánta agua llevan?", WorkKind.ASK)
            )
        )
    }

    // The 158 conversations of 2026-12-29: a search of the web could be taken for a question beside, and its turn was
    // given other tools.
    @Test
    fun `what is asked of the web is no question beside it, unless a mark says so`() = runTest {
        val asked = listOf("search the web for how to prune basil", "busca precios de macetas. ¿y cuánta luz quiere?")
        assertEquals(listOf(false, true), asked.map { isIn(it, it, WorkKind.WEB) })
    }
}
