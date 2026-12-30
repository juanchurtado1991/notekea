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
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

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
            GhostTextNotesReader(),
            GhostModelJson()
        )

        val page = ReadPage("https://example.org/arepas", "Arepas\nCorn flour and salt.")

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

    @Test
    fun `a list of sites ends the note whatever its heading, a heading over text is no list`() {
        val untitled = listOf(ReadPage(train, ""))
        val listing = "Hi.\n\n## Para leer\n- [Pena]($sintra)\n- cp.pt"
        val prose = "Hi.\n\n## Sources\nWhat I found on the trains."

        assertEquals(
            listOf("$listing\n- [rome2rio.com]($train)", "$prose\n\n## Sources\n- [rome2rio.com]($train)"),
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
