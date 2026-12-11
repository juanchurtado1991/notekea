package app.notekea.chat.presentation

import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.domain.ChatScope
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.SavedAnswer
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's design B (2026-12-10): Save as note under an answer asks for a note of the answer, word for word,
 * its citations leading to their notes; "ok save that" had saved nothing (the held-out suite).
 */
class SavedAnswerTest {
    @Test
    fun `the answer under the request is the new note's text, its citations named as links`() {
        val entry = ChatEntry(
            id = 1,
            question = "q libros tengo?",
            scope = ChatScope.VAULT,
            step = ChatStep.DONE,
            answer = "Tienes 2 libros: Dune [1] y Sapiens [2].",
            sources = listOf(
                source(number = 1, note = "Books/Dune.md"),
                source(number = 2, note = "Books/Sapiens.md")
            ),
            scopeName = null,
            outcome = null,
            error = null
        )

        val request = SavedAnswer.requestOf(
            request = "Guarda esta respuesta como nota",
            entry = entry
        )

        assertEquals(
            expected = "Tienes 2 libros: Dune [1] y Sapiens [2].\n\n" +
                "[1] [[Dune]]\n[2] [[Sapiens]]",
            actual = PastedText.of(request = request)
        )
    }

    private fun source(number: Int, note: String) = AnswerSource(
        number = number,
        note = RelativePath(value = note),
        headingPath = emptyList(),
        range = IntRange.EMPTY,
        text = ""
    )
}
