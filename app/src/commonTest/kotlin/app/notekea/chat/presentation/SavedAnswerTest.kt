package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.plan.ReadPage
import app.notekea.chat.presentation.model.ChatEntry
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
    private val answered = ChatEntry(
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
        outcome = TurnOutcome.ANSWERED,
        error = null
    )

    @Test
    fun `the answer under the request is the new note's text, its citations named as links`() {
        val request = SavedAnswer.requestOf(request = REQUEST, entry = answered)

        assertEquals(
            expected = listOf(
                "Tienes 2 libros: Dune [1] y Sapiens [2].\n\n[1] [[Dune]]\n[2] [[Sapiens]]",
                REQUEST
            ),
            actual = listOf(PastedText.of(request = request), PastedText.wordsOf(request = request))
        )
    }

    // The review of #249: an answer holding the request's own markers was cut at them.
    @Test
    fun `an answer with no sources, or one holding the request's markers, is kept whole`() {
        val marked = "Uno.${PastedText.GOES_ON}dos.${PastedText.ASKED_BACK}tres."
        val entry = answered.copy(answer = marked, sources = emptyList())

        val kept = PastedText.of(request = SavedAnswer.requestOf(request = REQUEST, entry = entry))

        assertEquals(
            expected = marked.replace(oldValue = "\n\n", newValue = "\n"),
            actual = kept
        )
    }

    // The review of #249: a question back is no answer to keep, nor a web page's answer or a reply of no note.
    @Test
    fun `only a finished answer from the notes may be saved`() {
        val page = ReadPage(address = "https://example.org", text = "Dune")

        assertEquals(
            expected = listOf(true, false, false, false, false),
            actual = listOf(
                answered,
                answered.copy(askedBack = "Which note?"),
                answered.copy(options = listOf("Dune", "Sapiens")),
                answered.copy(pages = listOf(page)),
                answered.copy(sources = emptyList())
            ).map { SavedAnswer.isSavable(entry = it) }
        )
    }

    // Practice web 11 (2026-12-15): "save that to a new note in ideas with the link" after a web answer saved nothing.
    @Test
    fun `a typed message may ask to keep an answer from the web, never a question back`() {
        val page = ReadPage(address = "https://example.org", text = "Dune")

        assertEquals(
            expected = listOf(true, false, false),
            actual = listOf(
                answered.copy(pages = listOf(page), sources = emptyList()),
                // The first batch's web 3: "guárdala" kept a recipe "no encontrada".
                answered.copy(answer = "No se encuentra una receta fácil en los textos proporcionados."),
                answered.copy(askedBack = "Which note?")
            ).map { SavedAnswer.isKeepable(entry = it) }
        )
    }

    private fun source(number: Int, note: String) = AnswerSource(
        number = number,
        note = RelativePath(value = note),
        headingPath = emptyList(),
        range = IntRange.EMPTY,
        text = ""
    )

    private companion object {
        const val REQUEST = "Guarda esta respuesta como nota"
    }
}
