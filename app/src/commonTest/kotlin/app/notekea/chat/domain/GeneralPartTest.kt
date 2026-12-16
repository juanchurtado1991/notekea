package app.notekea.chat.domain

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionStep
import app.notekea.chat.domain.plan.ComposeNotesUseCase
import app.notekea.chat.domain.plan.GeneralPart
import app.notekea.chat.domain.plan.ReadPage
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's choice of 2026-12-09: "crea una nota con la receta de arepas de queso" had no cheese, as the notes
 * have none. What the request asks and the notes lack is written apart, under "No viene de tus notas", and its
 * figures are not checked against the notes.
 */
class GeneralPartTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val recipe = RelativePath(value = "Recipes/Arepas.md")

    private val compose = ComposeNotesUseCase(
        llmEngine = engine,
        noteTextCache = NoteTextCache(contentStore = store),
        notesReader = GhostTextNotesReader()
    )

    @Test
    fun `what the notes lack is set apart under its heading, its figures not refused`() = runTest {
        store.texts[recipe] = "# Arepas\n\n- 2 cups of corn flour\n- 1 teaspoon of salt"

        engine.reply = {
            "- 2 cups of corn flour\n- 1 teaspoon of salt\n${WritePrompt.GENERAL_MARK}\n- 100 g de queso rallado"
        }

        val written = compose(
            ActionStep(
                kind = ActionKind.WRITE_FROM_NOTES,
                notes = listOf(recipe),
                title = "Arepas de queso"
            ),
            "crea una nota con la receta de arepas de queso",
            VAULT,
            listOf(entry(path = recipe.value))
        )

        val text = (written as Outcome.Success).value.content.single().text

        val asked = engine.generated.count {
            it.first().text.startsWith(prefix = "You write the body")
        }

        assertEquals(
            expected = listOf(true, true, false, 1),
            actual = listOf(
                "## No viene de tus notas\n\n- 100 g de queso rallado" in text,
                text.indexOf(string = "[[Arepas]]") < text.indexOf(string = "## No viene"),
                WritePrompt.GENERAL_MARK in text,
                asked
            )
        )
    }

    // Practice 11 (2026-12-15): "@general@@" was left in the note, its part shown as the notes'.
    @Test
    fun `a mark written a sign short still sets the general part apart`() {
        assertEquals(
            expected = listOf("- 3 avocados" to "- Olive oil", "- 3 avocados" to "- Olive oil"),
            actual = listOf("@general@@", WritePrompt.GENERAL_MARK).map {
                GeneralPart.split(text = "- 3 avocados\n$it\n- Olive oil")
            }
        )
    }

    // Review: a mark written twice is not kept, and a note of general knowledge alone is all checked as the notes'.
    @Test
    fun `every mark is taken out, and general knowledge alone is no part of its own`() {
        val mark = WritePrompt.GENERAL_MARK

        assertEquals(
            expected = listOf<Any?>(
                "From the notes." to "Cheese.\nMore cheese.",
                "Only cheese." to null
            ),
            actual = listOf(
                GeneralPart.split(text = "From the notes.\n$mark\nCheese.\n$mark\nMore cheese."),
                GeneralPart.split(text = "$mark\nOnly cheese.")
            )
        )
    }

    // Review: written from a page, a note holds nothing of the model's, not even under its heading.
    @Test
    fun `a note written from a page has no part of general knowledge`() = runTest {
        val page = ReadPage(
            address = "https://example.org/arepas",
            text = "Arepas: corn flour and salt."
        )

        engine.reply = { "Corn flour and salt.\n${WritePrompt.GENERAL_MARK}\n- 100 g of cheese" }

        val written = compose(
            ActionStep(kind = ActionKind.WRITE_FROM_NOTES, pages = listOf(page), title = "Arepas"),
            "write a note of this page",
            VAULT,
            emptyList()
        )

        val text = (written as Outcome.Success).value.content.single().text

        assertEquals(
            expected = false,
            actual = "cheese" in text || "Not from your notes" in text
        )
    }

    // Suite3 web 4, batch 20a: told to reply NOT_FOUND when the sources say nothing of the request, the writer
    // refused a fetched flights page asked to be kept, and no note was saved. Only notes of the vault may be refused.
    @Test
    fun `the writer of a note from a fetched page is never asked to refuse it`() = runTest {
        val page = ReadPage(
            address = "https://example.org/flights",
            text = "Madrid to Lisbon from 25 euros."
        )

        engine.reply = { "One-way flights from 25 euros." }

        compose(
            ActionStep(kind = ActionKind.WRITE_FROM_NOTES, pages = listOf(page), title = "Flights"),
            "si, guárdalo",
            VAULT,
            emptyList()
        )

        val pageAsked = engine.generated.first().first().text
        store.texts[recipe] = "# Arepas\n\n- 2 cups of corn flour"

        compose(
            ActionStep(
                kind = ActionKind.WRITE_FROM_NOTES,
                notes = listOf(recipe),
                title = "Origin"
            ),
            "crea una nota sobre el origen de las especies",
            VAULT,
            listOf(entry(path = recipe.value))
        )

        // The developer, 2026-12-14: notes about something else may still be refused, as no note of the request.
        val notesAsked = engine.generated.last().first().text

        assertEquals(
            expected = listOf(false, true),
            actual = listOf(
                AnswerPrompt.NOT_FOUND in pageAsked,
                AnswerPrompt.NOT_FOUND in notesAsked
            )
        )
    }

    // The user suite, 2026-12-09: a summary of Dune got the plot "not from your notes", which nobody asked for.
    @Test
    fun `a part about nothing the request asks and the notes lack is left out`() = runTest {
        val dune = RelativePath(value = "Books/Dune.md")
        store.texts[dune] = "# Dune\n\nDesert politics, water as power."

        engine.reply = {
            "This note sums up Dune: desert politics, water as power.\n${WritePrompt.GENERAL_MARK}\n" +
                "This note adds the spice melange on Arrakis."
        }

        val written = compose(
            ActionStep(
                kind = ActionKind.WRITE_FROM_NOTES,
                notes = listOf(dune),
                title = "Summary of Dune"
            ),
            "summarize my Dune note in a new note",
            VAULT,
            listOf(entry(path = dune.value))
        )

        val text = (written as Outcome.Success).value.content.single().text

        assertEquals(
            expected = false,
            actual = "melange" in text || "Not from your notes" in text
        )
    }
}
