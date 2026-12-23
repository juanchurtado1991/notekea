package app.notekea.chat.presentation

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.SavedAnswer
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** Save as note asks for a note of the answer word for word, its citations leading to their notes. */
class SavedAnswerTest {
    private val answered = ChatEntry(
        1,
        "q libros tengo?",
        ChatScope.VAULT,
        ChatStep.WRITING,
        "Tienes 2 libros: Dune [1] y Sapiens [2].",
        listOf(
            source(1, "Books/Dune.md"),
            source(2, "Books/Sapiens.md")
        ),
        null,
        TurnOutcome.ANSWERED,
        null
    )

    @Test
    fun `the answer under the request is the new note's text, its citations named as links`() {
        val request = SavedAnswer.requestOf(REQUEST, answered, emptyList())

        assertEquals(
            listOf(
                "Tienes 2 libros: Dune [1] y Sapiens [2].\n\n[1] [[Dune]]\n[2] [[Sapiens]]",
                REQUEST
            ),
            listOf(request.given, request.words)
        )
    }

    @Test
    fun `a source is linked by its name, or by its path when other files share it`() {
        val cited = listOf("Books/Dune.pdf", "Books/Sapiens.md", "Books/Emma.md", "Books/Persuasion.pdf")
        val entry = answered.copy(sources = cited.mapIndexed { index, note -> source(index + 1, note) })
        val vault = (cited + "Films/Sapiens.md" + "Old/Dune.pdf").map(::RelativePath)

        assertEquals(
            listOf(
                "[1] [[Books/Dune.pdf]]",
                "[2] [[Books/Sapiens]]",
                "[3] [[Emma]]",
                "[4] [[Persuasion.pdf]]"
            ),
            SavedAnswer
                .requestOf(REQUEST, entry, vault)
                .given
                .orEmpty()
                .lines()
                .takeLast(4)
        )
    }

    // The review of #249: an answer holding the task's own leads was cut at them.
    @Test
    fun `an answer with no sources, or one holding the words of a longer task, is kept as written`() {
        val marked = "Uno.\n\nGoing on with it: dos.\n\nAsked back: tres."
        val entry = answered.copy(answer = marked, sources = emptyList())

        assertEquals(marked, SavedAnswer.requestOf(REQUEST, entry, emptyList()).given)
    }

    // The review of #249: a question back is no answer to keep, nor a web page's answer or a reply of no note.
    @Test
    fun `only a finished answer from the notes may be saved`() {
        val page = ReadPage("https://example.org", "Dune")

        assertEquals(
            listOf(true, false, false, false, false),
            listOf(
                answered,
                answered.copy(askedBack = "Which note?"),
                answered.copy(options = listOf("Dune", "Sapiens")),
                answered.copy(pages = listOf(page)),
                answered.copy(sources = emptyList())
            ).map { SavedAnswer.isSavable(it) }
        )
    }

    // Practice web 11 (2026-12-15): "save that to a new note in ideas with the link" after a web answer saved nothing.
    @Test
    fun `a typed message may ask to keep an answer from the web, never a question back`() {
        val page = ReadPage("https://example.org", "Dune")

        assertEquals(
            listOf(true, false, false),
            listOf(
                answered.copy(pages = listOf(page), sources = emptyList()),
                // The first batch's web 3: "guárdala" kept a recipe "no encontrada".
                answered.copy(outcome = TurnOutcome.NOT_FOUND),
                answered.copy(askedBack = "Which note?")
            ).map { SavedAnswer.isKeepable(it) }
        )
    }

    private fun source(number: Int, note: String) = AnswerSource(
        number,
        RelativePath(note),
        emptyList(),
        IntRange.EMPTY,
        ""
    )

    private companion object {
        const val REQUEST = "Guarda esta respuesta como nota"
    }
}
