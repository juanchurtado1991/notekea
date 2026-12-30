package app.notekea.feature.chat.domain.loop

import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.feature.chat.domain.model.SaidWords
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.Asked
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class QuestionBesideTest {
    private suspend fun isIn(
        task: String,
        question: String,
        kind: WorkKind = WorkKind.ORGANIZE,
        web: String = ""
    ): Boolean = QuestionBeside.isIn(
        ToolContext(
            VAULT,
            emptyList(),
            TurnTask(task),
            null,
            routed = kind,
            reading = Asked(web, emptySet()),
            words = SaidWords(WordsQuestions.QUESTION to listOf(question))
        )
    )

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

    @Test
    fun `what is asked of the web is no question beside it, unless a mark says so`() = runTest {
        val asked = listOf("search the web for how to prune basil", "busca precios de macetas. ¿y cuánta luz quiere?")
        assertEquals(listOf(false, true), asked.map { isIn(it, it, WorkKind.WEB) })
    }

    @Test
    fun `what the web is asked for a change is no question beside it, unless a mark says so`() = runTest {
        val searched = "find out how many pages Dune has"
        val asked = listOf("$searched and put it in its note", "$searched and put it in its note. is it any good?")
        assertEquals(listOf(false, true), asked.map { isIn(it, searched, web = searched) })
    }
}
