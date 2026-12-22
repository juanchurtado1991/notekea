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
    private suspend fun isIn(task: TurnTask, kind: WorkKind = WorkKind.ORGANIZE): Boolean = QuestionBeside.isIn(
        ToolContext(
            VAULT,
            emptyList(),
            task,
            null,
            routed = kind,
            words = SaidWords(WordsQuestions.QUESTION to listOf("the question"))
        )
    )

    @Test
    fun `a question is looked for where the newest message marks one beside a change`() = runTest {
        val link = "add https://www.youtube.com/watch?v=abc123 to my videos note"

        assertEquals(
            listOf(true, false, false, false),
            listOf(
                isIn(TurnTask("cuánta agua llevan? y cambia el reposo")),
                isIn(TurnTask("cuánto me queda?").goingOn("ponle un total a la tabla")),
                isIn(TurnTask(link)),
                isIn(TurnTask("cuánta agua llevan?"), WorkKind.ASK)
            )
        )
    }
}
