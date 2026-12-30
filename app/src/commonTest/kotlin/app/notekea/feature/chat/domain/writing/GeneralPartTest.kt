package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.prompt.AnswerPrompt
import app.notekea.feature.chat.domain.prompt.WritePrompt
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class GeneralPartTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val recipe = RelativePath("Recipes/Arepas.md")

    private val compose = ComposeNotesUseCase(
        engine,
        NoteTextCache(store),
        GhostTextNotesReader(),
        GhostModelJson()
    )

    @Test
    fun `what the notes lack is set apart under its heading, its figures not refused`() = runTest {
        store.texts[recipe] = "# Arepas\n\n- 2 cups of corn flour\n- 1 teaspoon of salt"

        engine.reply = {
            "- 2 cups of corn flour\n- 1 teaspoon of salt\n${WritePrompt.GENERAL_MARK}\n- 100 g de queso rallado"
        }

        val written = compose(
            ActionStep(
                ActionKind.WRITE_FROM_NOTES,
                listOf(recipe),
                title = "Arepas de queso"
            ),
            TurnTask("crea una nota con la receta de arepas de queso"),
            VAULT,
            listOf(entry(recipe.value))
        )

        val text = (written as Outcome.Success)
            .value.content
            .single()
            .text

        val asked = engine.generated.count {
            it.first().text.startsWith("You write the body")
        }

        assertEquals(
            listOf(true, true, false, 1),
            listOf(
                "## No viene de tus notas\n\n- 100 g de queso rallado" in text,
                text.indexOf(string = "[[Arepas]]") < text.indexOf("## No viene"),
                WritePrompt.GENERAL_MARK in text,
                asked
            )
        )
    }

    @Test
    fun `a mark written a sign short still sets the general part apart`() {
        assertEquals(
            listOf("- 3 avocados" to "- Olive oil", "- 3 avocados" to "- Olive oil"),
            listOf("@general@@", WritePrompt.GENERAL_MARK).map {
                GeneralPart.split("- 3 avocados\n$it\n- Olive oil")
            }
        )
    }

    @Test
    fun `every mark is taken out, and general knowledge alone is no part of its own`() {
        val mark = WritePrompt.GENERAL_MARK

        assertEquals(
            listOf<Any?>("From the notes." to "Cheese.\nMore cheese.", "Only cheese." to null),
            listOf(
                GeneralPart.split("From the notes.\n$mark\nCheese.\n$mark\nMore cheese."),
                GeneralPart.split("$mark\nOnly cheese.")
            )
        )
    }

    @Test
    fun `a note written from a page has no part of general knowledge`() = runTest {
        val page = ReadPage("https://example.org/arepas", "Arepas: corn flour and salt.")

        engine.reply = { "Corn flour and salt.\n${WritePrompt.GENERAL_MARK}\n- 100 g of cheese" }

        val written = compose(
            ActionStep(ActionKind.WRITE_FROM_NOTES, pages = listOf(page), title = "Arepas"),
            TurnTask("write a note of this page"),
            VAULT,
            emptyList()
        )

        val text = (written as Outcome.Success)
            .value.content
            .single()
            .text

        assertEquals(false, "cheese" in text || "Not from your notes" in text)
    }

    @Test
    fun `the writer of a note from a fetched page is never asked to refuse it`() = runTest {
        val page = ReadPage("https://example.org/flights", "Madrid to Lisbon from 25 euros.")

        engine.reply = { "One-way flights from 25 euros." }

        compose(
            ActionStep(ActionKind.WRITE_FROM_NOTES, pages = listOf(page), title = "Flights"),
            TurnTask("si, guárdalo"),
            VAULT,
            emptyList()
        )

        val pageAsked = engine.generated
            .first()
            .first()
            .text
        store.texts[recipe] = "# Arepas\n\n- 2 cups of corn flour"

        compose(
            ActionStep(
                ActionKind.WRITE_FROM_NOTES,
                listOf(recipe),
                title = "Origin"
            ),
            TurnTask("crea una nota sobre el origen de las especies"),
            VAULT,
            listOf(entry(recipe.value))
        )

        val notesAsked = engine.generated
            .last()
            .first()
            .text

        assertEquals(
            listOf(false, true),
            listOf(AnswerPrompt.NOT_FOUND in pageAsked, AnswerPrompt.NOT_FOUND in notesAsked)
        )
    }

    @Test
    fun `a part about nothing the request asks and the notes lack is left out`() = runTest {
        val dune = RelativePath("Books/Dune.md")
        store.texts[dune] = "# Dune\n\nDesert politics, water as power."

        engine.reply = {
            "This note sums up Dune: desert politics, water as power.\n${WritePrompt.GENERAL_MARK}\n" +
                "This note adds the spice melange on Arrakis."
        }

        val written = compose(
            ActionStep(
                ActionKind.WRITE_FROM_NOTES,
                listOf(dune),
                title = "Summary of Dune"
            ),
            TurnTask("summarize my Dune note in a new note"),
            VAULT,
            listOf(entry(dune.value))
        )

        val text = (written as Outcome.Success)
            .value.content
            .single()
            .text

        assertEquals(false, "melange" in text || "Not from your notes" in text)
    }
}
