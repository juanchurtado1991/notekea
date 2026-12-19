package app.notekea.chat.domain.loop

import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Practice 22 (2026-12-16): a question asked beside a change was never answered. */
class QuestionBesideTest {
    private suspend fun isIn(task: String, kind: WorkKind = WorkKind.ORGANIZE): Boolean =
        QuestionBeside.isIn(
            context = ToolContext(
                vaultPath = VAULT,
                notes = emptyList(),
                task = task,
                openNote = null,
                routed = kind,
                words = SaidWords(WordsQuestions.QUESTION to listOf("the question"))
            )
        )

    @Test
    fun `a question is looked for where the newest message marks one beside a change`() = runTest {
        val link = "add https://www.youtube.com/watch?v=abc123 to my videos note"

        assertEquals(
            expected = listOf(true, false, false, false),
            actual = listOf(
                isIn(task = "cuánta agua llevan? y cambia el reposo"),
                isIn(task = "cuánto me queda?${PastedText.GOES_ON}ponle un total a la tabla"),
                isIn(task = link),
                isIn(task = "cuánta agua llevan?", kind = WorkKind.ASK)
            )
        )
    }
}
