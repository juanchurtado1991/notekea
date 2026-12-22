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
        held: String = "all"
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
                ActionField.TEXT to "lo que sé de las ranas"
            ),
            listOf(recipes.value)
        )

        return check.stepOf(
            AgentProposal(steps = listOf(frogs)),
            emptyList(),
            TurnTask("crea una nota sobre ranas"),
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

    private companion object {
        const val AREPAS = "# Arepas\n\nCornmeal, water and salt, kneaded and grilled."
    }
}
