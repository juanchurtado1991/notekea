package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.words.SaidWords
import app.notekea.chat.domain.tool.words.WordsQuestions
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * "Crea una nota de reunión con Ana para hoy usando la plantilla de reuniones" left Templates/Meeting out, as the task
 * did not write its name, and the E4B wrote the note from another meeting instead (the user suite of 2026-12-08).
 */
class AskedTemplateTest {
    // What the tool says of the new note the model asked for with Templates/Meeting, for [task].
    private suspend fun saidFor(task: String, template: String = ""): String {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf("Templates/Meeting.md", "Meetings/1-1 Ana.md").map { entry(path = it) },
            task = task,
            openNote = null,
            words = SaidWords(WordsQuestions.NEW_NOTE to listOf(template))
        )

        return ChangeTools
            .createNote
            .run(
                call = ToolCall(
                    name = ChangeTools.createNote.name,
                    arguments = mapOf("title" to "Reunión con Ana", "template" to "Templates/Meeting")
                ),
                context = context
            )
            .forModel
    }

    @Test
    fun `a template of the vault the task asks for in other words is kept, never one it does not ask for`() =
        runTest {
            val asked = "crea una nota de reunión con Ana usando la plantilla de reuniones"
            val unasked = "crea una nota vacía llamada Reunión semanal"

            val leftOut = "the template \"Templates/Meeting\""

            assertEquals(
                expected = listOf(false, true),
                actual = listOf(
                    saidFor(task = asked, template = "la plantilla de reuniones"),
                    saidFor(task = unasked)
                ).map {
                    leftOut in it
                }
            )
        }

    // Suite3 9 (2026-12-16): "creala como nota en Meetings" made the meeting template, and kept none of the answer.
    @Test
    fun `an answer to keep is never made from a template, its text would be lost`() = runTest {
        val said = saidFor(
            task = "creala como nota en Meetings${PastedText.KEPT}El lanzamiento es en noviembre.",
            template = "Meetings"
        )

        assertTrue(actual = "the template \"Templates/Meeting\"" in said)
    }

    // The review of 2026-12-16: a thanks under the request left out the template it names.
    @Test
    fun `a second line under the request leaves the template it names`() = runTest {
        val said = saidFor(
            task = "crea una nota de reunión con Ana usando la plantilla de reuniones\n\ngracias!",
            template = "Templates/Meeting"
        )

        assertTrue(actual = "Left out" !in said && "left out" !in said)
    }
}
