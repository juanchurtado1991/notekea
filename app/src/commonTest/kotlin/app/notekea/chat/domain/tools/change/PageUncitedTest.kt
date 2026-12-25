package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A text added in a turn with a page to cite says which page it is from, or that it is from none. */
class PageUncitedTest {
    private val page = ReadPage("https://monastery.example.pt/hours", "Open from 09:30 to 17:30.")

    // Whether each append of [texts] is added, in one turn that read [pages] after [lastAnswer].
    private suspend fun told(
        pages: List<ReadPage>,
        vararg texts: String,
        lastAnswer: String? = null
    ): List<Boolean> = repliesTo(pages, texts.toList(), lastAnswer).map { it.startsWith("append: added") }

    private suspend fun repliesTo(pages: List<ReadPage>, texts: List<String>, lastAnswer: String?): List<String> {
        val context = ToolContext(
            VAULT,
            listOf(entry("Trips/Lisbon.md")),
            TurnTask("add the monastery's hours to Trips/Lisbon"),
            null,
            lastAnswer = lastAnswer
        )

        pages.forEach { context.web.keep(it) }

        return texts.map { text ->
            replyOf(
                ChangeTools.append,
                context,
                ActionField.NOTE.written to "Trips/Lisbon",
                ActionField.TEXT.written to text
            )
        }
    }

    @Test
    fun `a text with no page is held once, a cited one and a turn with no page read are not`() = runTest {
        val text = "Open from 09:30 to 17:30."

        assertEquals(
            listOf(listOf(false, true), listOf(true), listOf(true), listOf(true)),
            listOf(
                told(listOf(page), text, text),
                told(listOf(page), "$text [@1]"),
                told(listOf(page), "$text ${page.link}"),
                told(emptyList(), text)
            )
        )
    }

    // The review of 2026-12-25: any address passed for a citation, one mistyped too, and was saved in the note.
    @Test
    fun `a text with an address the turn never saw is asked for its page as one with none`() = runTest {
        val mistyped = "Open from 09:30 to 17:30 [monastery.example.pt](https://monastery.example.pt/hour)."

        assertEquals(listOf(false, true), told(listOf(page), mistyped, mistyped))
    }

    // "add that to my note" after an answer from the web: the text went in with no page, and nothing was said.
    @Test
    fun `the pages the last answer links are asked about as the ones read are, all by their numbers`() = runTest {
        val text = "Open from 09:30 to 17:30."
        val answer = "It opens at 09:30 ([visit.example.pt](https://visit.example.pt/lisbon))."

        val held = repliesTo(listOf(page), listOf(text), answer).single()

        assertEquals(
            listOf(listOf(false, true), listOf(true), true),
            listOf(
                told(emptyList(), text, text, lastAnswer = answer),
                told(emptyList(), "$text [@1]", lastAnswer = answer),
                "([@1] https://visit.example.pt/lisbon, [@2] ${page.address})" in held
            )
        )
    }
}
