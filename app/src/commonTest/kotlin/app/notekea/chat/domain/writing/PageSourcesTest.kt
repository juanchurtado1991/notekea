package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note written from pages lists the ones its text does not link. */
class PageSourcesTest {
    private val sintra = "https://www.sintra-portugal.com/horarios"
    private val train = "https://www.rome2rio.com/s/Lisboa/Sintra"

    private val pages = listOf(
        ReadPage(sintra, "Palacio da Pena: horarios\nAbre a las 9:30."),
        ReadPage(train, "Lisboa a Sintra en tren\nDesde Rossio."),
        ReadPage(train, "Lisboa a Sintra en tren\nDesde Rossio.")
    )

    @Test
    fun `the pages a note does not link are listed under it once, in its language, and a linked one is not`() {
        val written = "Abre a las 9:30. Tren desde Rossio ([Rome2rio]($train))."

        assertEquals(
            listOf(
                "$written\n\n## Fuentes\n- [Palacio da Pena: horarios]($sintra)",
                "Hello.\n\n## Sources\n- [Palacio da Pena: horarios]($sintra)\n" +
                    "- [Lisboa a Sintra en tren]($train)",
                "No pages."
            ),
            listOf(
                listed(written, pages, "haz una nota de cómo ir a Sintra"),
                listed("Hello.", pages, "write a note on Sintra"),
                listed("No pages.", emptyList(), "write a note")
            )
        )
    }

    // Review: the model's own sources list, its sites as plain words, goes on with the links, under no second heading.
    @Test
    fun `a note ending with its own sources list has the pages added to it, a link a page longer is no link to it`() {
        val written = "Abre a las 9:30 ($sintra/es).\n\n### Fuentes:\n- Rome2rio.com"
        val untitled = listOf(ReadPage(train, ""))

        assertEquals(
            listOf(
                "$written\n- [Palacio da Pena: horarios]($sintra)\n- [Lisboa a Sintra en tren]($train)",
                "Hi.\n\n## Fontes\n- [rome2rio.com]($train)"
            ),
            listOf(
                listed(written, pages, "haz una nota de Sintra"),
                listed("Hi.", untitled, "você pode escrever uma nota sobre o trem para Sintra? não sei qual")
            )
        )
    }

    @Test
    fun `a note written from a page the model names as a site lists the page under it`() = runTest {
        val engine = FakeLlmEngine()
        engine.reply = { "Corn flour and salt (example.org)." }

        val compose = ComposeNotesUseCase(
            engine,
            NoteTextCache(FakeNoteContentStore()),
            GhostTextNotesReader()
        )

        val page = ReadPage(
            "https://example.org/arepas",
            "Arepas\nCorn flour and salt."
        )

        val written = compose(
            ActionStep(ActionKind.WRITE_FROM_NOTES, pages = listOf(page), title = "Arepas"),
            TurnTask("write a note of this page"),
            VAULT,
            emptyList()
        )

        assertEquals(
            "Corn flour and salt (example.org).\n\n## Sources\n- [Arepas](https://example.org/arepas)",
            (written as Outcome.Success)
                .value
                .content
                .single()
                .text
                .substringAfter("# Arepas\n\n")
                .trim()
        )
    }

    // Step 9 of the review of 2026-12-19: a sources list is told by what it lists, links and sites, never by the words
    // of its heading. One named otherwise goes on; a heading over text of its own gets a list of its own.
    @Test
    fun `a list of sites ends the note whatever its heading, a heading over text is no list`() {
        val untitled = listOf(ReadPage(train, ""))
        val listing = "Hi.\n\n## Para leer\n- [Pena]($sintra)\n- cp.pt"
        val prose = "Hi.\n\n## Sources\nWhat I found on the trains."

        assertEquals(
            listOf(
                "$listing\n- [rome2rio.com]($train)",
                "$prose\n\n## Sources\n- [rome2rio.com]($train)"
            ),
            listOf(
                listed(listing, untitled, "write a note on Sintra"),
                listed(prose, untitled, "write a note on Sintra")
            )
        )
    }

    private fun listed(text: String, pages: List<ReadPage>, request: String): String =
        PageSources.listed(text, pages, request)

    @Test
    fun `a page without a title is listed by its site`() {
        val listed = PageSources.listed("Abre a las 9:30.", listOf(ReadPage(sintra, "")), "¿A qué hora abre?")

        assertEquals(true, listed.endsWith("- [sintra-portugal.com]($sintra)"))
    }
}
