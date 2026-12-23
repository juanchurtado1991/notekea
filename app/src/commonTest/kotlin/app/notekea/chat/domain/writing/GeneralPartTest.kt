package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.finish.ProposalVault
import app.notekea.chat.domain.finish.ProposalCheck
import app.notekea.chat.domain.finish.AgentProposal
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.chat.domain.turn.TurnTask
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

/** What the request asks and the notes lack is written apart, under "No viene de tus notas", its figures unchecked. */
class GeneralPartTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val recipe = RelativePath("Recipes/Arepas.md")

    private val compose = ComposeNotesUseCase(
        engine,
        NoteTextCache(store),
        GhostTextNotesReader()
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
            listOf(entry(recipe.value)),
            language = "Spanish"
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
    fun `the note of a card has its heading in the language the turn is told`() = runTest {
        store.texts[recipe] = "# Arepas\n\n- 2 cups of corn flour"
        engine.reply = { "- 2 cups of corn flour\n${WritePrompt.GENERAL_MARK}\n- 100 g de queso rallado" }

        val note = PlannedStep(
            ActionKind.WRITE_FROM_NOTES,
            mapOf(
                ActionField.TITLE to "Arepas de queso",
                ActionField.TEXT to "la receta de arepas de queso"
            ),
            listOf(recipe.value)
        )

        val card = ProposalCheck(CheckPlanUseCase(), compose).stepOf(
            AgentProposal(listOf(note), language = "Spanish"),
            emptyList(),
            TurnTask("arepas de queso"),
            ProposalVault(
                VAULT,
                listOf(entry(recipe.value)),
                null
            ),
            {}
        ) as AgentStep.Proposed

        val text = card.steps
            .single()
            .content
            .single()
            .text

        assertEquals(true, "## No viene de tus notas" in text)
    }

    // Practice 11 (2026-12-15): "@general@@" was left in the note, its part shown as the notes'.
    @Test
    fun `a mark written a sign short still sets the general part apart`() {
        assertEquals(
            listOf("- 3 avocados" to "- Olive oil", "- 3 avocados" to "- Olive oil"),
            listOf("@general@@", WritePrompt.GENERAL_MARK).map {
                GeneralPart.split("- 3 avocados\n$it\n- Olive oil")
            }
        )
    }

    // Review: a mark written twice is not kept, and a note of general knowledge alone is all checked as the notes'.
    @Test
    fun `every mark is taken out, and general knowledge alone is no part of its own`() {
        val mark = WritePrompt.GENERAL_MARK

        assertEquals(
            listOf<Any?>(
                "From the notes." to "Cheese.\nMore cheese.",
                "Only cheese." to null
            ),
            listOf(
                GeneralPart.split("From the notes.\n$mark\nCheese.\n$mark\nMore cheese."),
                GeneralPart.split("$mark\nOnly cheese.")
            )
        )
    }

    // Review: written from a page, a note holds nothing of the model's, not even under its heading.
    @Test
    fun `a note written from a page has no part of general knowledge`() = runTest {
        val page = ReadPage(
            "https://example.org/arepas",
            "Arepas: corn flour and salt."
        )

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

        assertEquals(
            false,
            "cheese" in text || "Not from your notes" in text
        )
    }

    // Suite3 web 4, batch 20a: told to reply NOT_FOUND when the sources say nothing of the request, the writer
    // refused a fetched flights page asked to be kept, and no note was saved. Only notes of the vault may be refused.
    @Test
    fun `the writer of a note from a fetched page is never asked to refuse it`() = runTest {
        val page = ReadPage(
            "https://example.org/flights",
            "Madrid to Lisbon from 25 euros."
        )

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

        // The developer, 2026-12-14: notes about something else may still be refused, as no note of the request.
        val notesAsked = engine.generated
            .last()
            .first()
            .text

        assertEquals(
            listOf(false, true),
            listOf(
                AnswerPrompt.NOT_FOUND in pageAsked,
                AnswerPrompt.NOT_FOUND in notesAsked
            )
        )
    }

    // The user suite, 2026-12-09: a summary of Dune got the plot "not from your notes", which nobody asked for.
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

        assertEquals(
            false,
            "melange" in text || "Not from your notes" in text
        )
    }
}
