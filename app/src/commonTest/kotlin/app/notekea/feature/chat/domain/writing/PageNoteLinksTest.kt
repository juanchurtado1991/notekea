package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.prompt.WritePrompt
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class PageNoteLinksTest {
    private val engine = FakeLlmEngine()

    private val compose = ComposeNotesUseCase(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        GhostTextNotesReader(),
        GhostModelJson()
    )

    private val page = ReadPage(
        "https://www.ecojardin.org/plantas-para-pimientos",
        "Plantas para pimientos: la albahaca repele pulgones."
    )

    @Test
    fun `a page is cited by its site, and a link wrapped as a note's is unwrapped`() = runTest {
        engine.reply = { "- La albahaca repele pulgones [[ecojardin.org](${page.address})]." }

        val written = compose(
            ActionStep(ActionKind.WRITE_FROM_NOTES, pages = listOf(page), title = "Plantas"),
            TurnTask("hazme una nota con fuentes"),
            VAULT,
            emptyList()
        )

        val text = (written as Outcome.Success)
            .value.content
            .single()
            .text
        val asked = engine.generated.first().joinToString { it.text }

        assertEquals(
            listOf(true, true, false),
            listOf(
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
            ActionKind.WRITE_FROM_NOTES,
            pages = listOf(page),
            title = "Plantas"
        )

        compose(step, TurnTask("hazme una nota con fuentes"), VAULT, emptyList())

        // Three tokens a word, and two hundred for a page's links.
        val words = WritePrompt.wordsFor(1, page.text.length)
        val most = engine.options.first().maxTokens
        val expected = words * 3 + 200
        assertEquals(expected, most)
    }

    @Test
    fun `a note is asked for no more words than what it is written from`() {
        assertEquals(
            listOf(60, 150, 240),
            listOf(100, 900, 9_000).map { chars ->
                WritePrompt.askedFor(240, chars)
            }
        )
    }
}
