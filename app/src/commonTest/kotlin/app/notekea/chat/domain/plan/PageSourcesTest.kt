package app.notekea.chat.domain.plan

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A note written from pages lists the ones its text does not link (the live web suite, batch 12, 2026-12-12: the
 * Sintra note named "Rome2rio.com" as plain text and left out the page most of it came from).
 */
class PageSourcesTest {
    private val sintra = "https://www.sintra-portugal.com/horarios"
    private val train = "https://www.rome2rio.com/s/Lisboa/Sintra"

    private val pages = listOf(
        ReadPage(address = sintra, text = "Palacio da Pena: horarios\nAbre a las 9:30."),
        ReadPage(address = train, text = "Lisboa a Sintra en tren\nDesde Rossio."),
        ReadPage(address = train, text = "Lisboa a Sintra en tren\nDesde Rossio.")
    )

    @Test
    fun `the pages a note does not link are listed under it once, in its language, and a linked one is not`() {
        val written = "Abre a las 9:30. Tren desde Rossio ([Rome2rio]($train))."

        assertEquals(
            expected = listOf(
                "$written\n\n## Fuentes\n- [Palacio da Pena: horarios]($sintra)",
                "Hello.\n\n## Sources\n- [Palacio da Pena: horarios]($sintra)\n" +
                    "- [Lisboa a Sintra en tren]($train)",
                "No pages."
            ),
            actual = listOf(
                PageSources.listed(written, pages, ReplyLanguage.SPANISH),
                PageSources.listed("Hello.", pages, ReplyLanguage.ENGLISH),
                PageSources.listed("No pages.", emptyList(), ReplyLanguage.ENGLISH)
            )
        )
    }

    @Test
    fun `a note written from a page the model names as a site lists the page under it`() = runTest {
        val engine = FakeLlmEngine()
        engine.reply = { "Corn flour and salt (example.org)." }

        val compose = ComposeNotesUseCase(
            llmEngine = engine,
            noteTextCache = NoteTextCache(contentStore = FakeNoteContentStore()),
            notesReader = GhostTextNotesReader()
        )

        val page = ReadPage(
            address = "https://example.org/arepas",
            text = "Arepas\nCorn flour and salt."
        )

        val written = compose(
            ActionStep(kind = ActionKind.WRITE_FROM_NOTES, pages = listOf(page), title = "Arepas"),
            "write a note of this page",
            VAULT,
            emptyList()
        )

        assertEquals(
            expected = "Corn flour and salt (example.org).\n\n## Sources\n- [Arepas](https://example.org/arepas)",
            actual = (written as Outcome.Success)
                .value
                .content
                .single()
                .text
                .substringAfter(delimiter = "# Arepas\n\n")
                .trim()
        )
    }
}
