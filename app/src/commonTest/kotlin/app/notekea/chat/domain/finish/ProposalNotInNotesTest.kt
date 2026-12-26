package app.notekea.chat.domain.finish

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** A note the notes hold nothing for is no card: the turn says it found nothing and offers the web. */
class ProposalNotInNotesTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val recipes = RelativePath("Arepas.md")

    private val check = ProposalCheck(
        CheckPlanUseCase(),
        ComposeNotesUseCase(
            engine,
            NoteTextCache(store),
            GhostTextNotesReader()
        )
    )

    // The turn's end when the writer writes [written] and is said, if asked, that the notes hold [held] of it.
    private suspend fun endOf(
        written: String,
        text: String = AREPAS,
        held: String = "all"
    ): AgentStep = endOf({ written }, text, held)

    private suspend fun endOf(
        draft: () -> String,
        text: String = AREPAS,
        held: String = "all",
        request: String = "crea una nota sobre ranas",
        what: String = "lo que sé de las ranas"
    ): AgentStep {
        store.texts[recipes] = text

        engine.reply = { messages ->
            val isQuestion = messages.first().text.startsWith("Say how much")
            if (isQuestion) "{\"holds\": \"$held\"}" else draft()
        }

        val frogs = PlannedStep(
            ActionKind.WRITE_FROM_NOTES,
            mapOf(
                ActionField.TITLE to "Ranas",
                ActionField.TEXT to what
            ),
            listOf(recipes.value)
        )

        return check.stepOf(
            AgentProposal(steps = listOf(frogs)),
            emptyList(),
            TurnTask(request),
            ProposalVault(
                VAULT,
                listOf(entry(recipes.value)),
                null
            ),
            {}
        )
    }

    @Test
    fun `a note that only says the notes lack it is no card, and the web is offered for its subject`() = runTest {
        val end = endOf(
            "# Ranas\n\nNo se encuentra información sobre ranas en las notas proporcionadas.",
            held = "nothing"
        )

        assertEquals(
            AgentStep.Finished("", isWebOffered = true),
            end
        )
    }

    @Test
    fun `a note with what the notes say is still proposed`() = runTest {
        val end = endOf("# Arepas\n\nCornmeal, water and salt, kneaded and grilled ([[Arepas]]).")

        assertIs<AgentStep.Proposed>(end)
    }

    // The developer, 2026-12-14: "No se ha encontrado información sobre el origen de las especies… Las notas
    // disponibles tratan sobre Qwen 4" was written as a note; the writer now says so in one word, whatever language.
    @Test
    fun `a note the writer says the notes hold nothing for is no card, whatever its words`() = runTest {
        assertEquals(
            AgentStep.Finished("", isWebOffered = true),
            endOf(AnswerPrompt.NOT_FOUND)
        )
    }

    // The developer, 2026-12-14: asked for a note on RAM prices, the turn read today's empty daily note and said it
    // could read no text in it, as of a scanned PDF. A note with nothing written holds nothing: the web is offered.
    @Test
    fun `a note written from an empty note is no card, and the web is offered`() = runTest {
        val end = endOf("Prices of RAM in December 2026.", "")

        assertEquals(
            AgentStep.Finished("", isWebOffered = true),
            end
        )
    }

    @Test
    fun `a note written again only to say the notes hold nothing is no card either`() = runTest {
        val drafts = ArrayDeque(listOf("# Ranas\n\nLive 87 years ([[Ranas del Amazonas]]).", AnswerPrompt.NOT_FOUND))

        assertEquals(
            AgentStep.Finished("", isWebOffered = true),
            endOf(drafts::removeFirst)
        )
        assertEquals(0, drafts.size)
    }

    // "anota esto: …", its text on a line of its own as the reading leaves it, and a note about something else.
    @Test
    fun `a text the person gives is the note, whatever the notes hold and however the model asks it`() = runTest {
        val texts = listOf(
            "take note of this:" to "The boiler is serviced on Friday, call Olga first.",
            "anota esto:" to "La caldera se revisa el viernes; llama antes a Olga.",
            "これをメモして：" to "金曜日にボイラーの点検。"
        )

        texts.forEach { (asked, given) ->
            listOf(given, "a summary of it").forEach { what ->
                val end = endOf({ AnswerPrompt.NOT_FOUND }, request = "$asked\n$given", what = what)
                val step = assertIs<AgentStep.Proposed>(end).steps.single()

                assertEquals("# Ranas\n\n$given\n", step.content.single().text)
                assertEquals(true, step.isGiven)
            }
        }
    }

    // Two addresses to write from, their pages with nothing of it, were the whole note.
    @Test
    fun `the addresses given to write from are no text of the note, and a word beside them is`() = runTest {
        val urls = "https://example.org/frogs\n- https://example.com/ranas."

        val ends = listOf(urls, "Ranas: $urls").map { given ->
            endOf({ AnswerPrompt.NOT_FOUND }, request = "a note about frogs from these:\n$given")
        }

        assertEquals(AgentStep.Finished("", isWebOffered = true), ends.first())
        assertIs<AgentStep.Proposed>(ends.last())
    }

    @Test
    fun `a text the model repeats as the note's goes in as the person wrote it, never written again`() = runTest {
        val given = "Call Olga first: [[Boiler]] on Friday."

        val end = endOf(
            { "The boiler man comes on Friday, and Olga is to be called." },
            request = "take note of this:\n$given",
            what = "call olga first: [[Boiler]] on friday"
        )

        val step = assertIs<AgentStep.Proposed>(end).steps.single()
        assertEquals("# Ranas\n\n$given\n", step.content.single().text)
        assertEquals(0, engine.generated.size)
    }

    @Test
    fun `lines under a request that names its note may say how to write it, and the model writes it`() = runTest {
        val end = endOf(
            { "Cornmeal, water and salt, kneaded and grilled ([[Arepas]])." },
            request = "a note from Arepas\nwith the ingredients",
            what = "with the ingredients"
        )

        val step = assertIs<AgentStep.Proposed>(end).steps.single()
        assertEquals(true, "Cornmeal" in step.content.single().text)
    }

    private companion object {
        const val AREPAS = "# Arepas\n\nCornmeal, water and salt, kneaded and grilled."
    }
}
