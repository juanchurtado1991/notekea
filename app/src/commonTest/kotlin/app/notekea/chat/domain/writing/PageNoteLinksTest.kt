package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The live web suite's 5 at 4 bits, 2026-12-13: a note of companion plants was cut before its basil, as each of its
 * fifteen links wrote the page's long address twice, "[[address](address)]". A page is cited by its site, its links
 * have room of their own, and a link wrapped as a note's is the page's link alone.
 */
class PageNoteLinksTest {
    private val engine = FakeLlmEngine()

    private val compose = ComposeNotesUseCase(
        llmEngine = engine,
        noteTextCache = NoteTextCache(contentStore = FakeNoteContentStore()),
        notesReader = GhostTextNotesReader()
    )

    private val page = ReadPage(
        address = "https://www.ecojardin.org/plantas-para-pimientos",
        text = "Plantas para pimientos: la albahaca repele pulgones."
    )

    @Test
    fun `a page is cited by its site, and a link wrapped as a note's is unwrapped`() = runTest {
        engine.reply = { "- La albahaca repele pulgones [[ecojardin.org](${page.address})]." }

        val written = compose(
            ActionStep(kind = ActionKind.WRITE_FROM_NOTES, pages = listOf(page), title = "Plantas"),
            "hazme una nota con fuentes",
            VAULT,
            emptyList()
        )

        val text = (written as Outcome.Success).value.content.single().text
        val asked = engine.generated.first().joinToString { it.text }

        assertEquals(
            expected = listOf(true, true, false),
            actual = listOf(
                "[ecojardin.org](${page.address})" in asked,
                "- La albahaca repele pulgones [ecojardin.org](${page.address})." in text,
                "[[" in text
            )
        )
    }

    @Test
    fun `a note written from pages has room for their links`() = runTest {
        engine.reply = { "- La albahaca repele pulgones [ecojardin.org](${page.address})." }

        val step = ActionStep(
            kind = ActionKind.WRITE_FROM_NOTES,
            pages = listOf(page),
            title = "Plantas"
        )

        compose(step, "hazme una nota con fuentes", VAULT, emptyList())

        // Three tokens a word, and a page's links two hundred.
        val words = WritePrompt.wordsFor(notes = 1, chars = page.text.length)
        val most = engine.options.first().maxTokens
        val expected = words * 3 + 200
        assertEquals(expected = expected, actual = most)
    }

    // The first batch's 2 (2026-12-16): five notes of a line each asked for 240 words were filled with what none says.
    @Test
    fun `a note is asked for no more words than what it is written from`() {
        assertEquals(
            expected = listOf(60, 150, 240),
            actual = listOf(100, 900, 9_000).map { chars ->
                WritePrompt.askedFor(words = 240, chars = chars)
            }
        )
    }
}
