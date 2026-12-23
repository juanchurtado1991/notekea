package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note written from pages: each cited by its number, and no more words asked than they hold. */
class PageNoteLinksTest {
    private val engine = FakeLlmEngine()

    private val compose = ComposeNotesUseCase(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        GhostTextNotesReader()
    )

    private val page = ReadPage(
        "https://www.ecojardin.org/plantas-para-pimientos",
        "Plantas para pimientos: la albahaca repele pulgones."
    )

    private val other = ReadPage("https://huerto.example.org/riego", "Riego: dos veces por semana.")

    @Test
    fun `a page is read by its site and cited by its number, which the note has as its link`() = runTest {
        engine.reply = { "- La albahaca repele pulgones [@1]." }

        val written = compose(
            ActionStep(ActionKind.WRITE_FROM_NOTES, pages = listOf(page, other), title = "Plantas"),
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
            listOf(true, false, true, false),
            listOf(
                "### [@1] ecojardin.org\n" in asked,
                page.address in asked,
                "- La albahaca repele pulgones [ecojardin.org](${page.address})." in text,
                "[@" in text
            )
        )
    }

    // The first batch's 2 (2026-12-16): five notes of a line each asked for 240 words were filled with what none says.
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
