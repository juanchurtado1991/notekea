package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.model.SaidWords
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class AskedTemplateTest {
    private suspend fun saidFor(task: TurnTask, template: String = ""): String {
        val context = ToolContext(
            VAULT,
            listOf("Templates/Meeting.md", "Meetings/1-1 Ana.md").map { entry(it) },
            task,
            null,
            words = SaidWords(WordsQuestions.NEW_NOTE to listOf(template))
        )

        return replyOf(ChangeTools.createNote, context, "title" to "Reunión con Ana", "template" to "Templates/Meeting")
    }

    @Test
    fun `a template of the vault the task asks for in other words is kept, never one it does not ask for`() = runTest {
        val asked = "crea una nota de reunión con Ana usando la plantilla de reuniones"
        val unasked = "crea una nota vacía llamada Reunión semanal"

        val leftOut = "the template \"Templates/Meeting\""

        assertEquals(
            listOf(false, true),
            listOf(saidFor(TurnTask(asked), "la plantilla de reuniones"), saidFor(TurnTask(unasked))).map {
                leftOut in it
            }
        )
    }

    @Test
    fun `an answer to keep is never made from a template, its text would be lost`() = runTest {
        val said = saidFor(
            TurnTask("creala como nota en Meetings", kept = "El lanzamiento es en noviembre."),
            "Meetings"
        )

        assertTrue("the template \"Templates/Meeting\"" in said)
    }

    @Test
    fun `a second line under the request leaves the template it names`() = runTest {
        val said = saidFor(
            TurnTask("crea una nota de reunión con Ana usando la plantilla de reuniones\n\ngracias!"),
            "Templates/Meeting"
        )

        assertTrue("Left out" !in said && "left out" !in said)
    }
}
