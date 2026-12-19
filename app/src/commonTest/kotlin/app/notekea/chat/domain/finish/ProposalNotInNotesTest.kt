package app.notekea.chat.domain.finish

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.turn.AgentStep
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

/**
 * The developer's note about frogs, 2026-12-14: the notes held nothing on them, and the card proposed a note that only
 * said so. A note the notes hold nothing for is no card: the turn says it found nothing and offers the web.
 */
class ProposalNotInNotesTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val recipes = RelativePath(value = "Arepas.md")

    private val check = ProposalCheck(
        checkPlan = CheckPlanUseCase(),
        composeNotes = ComposeNotesUseCase(
            llmEngine = engine,
            noteTextCache = NoteTextCache(contentStore = store),
            notesReader = GhostTextNotesReader()
        )
    )

    // The turn's end when the writer writes [written] and is said, if asked, that the notes hold [held] of it.
    private suspend fun endOf(
        written: String,
        text: String = AREPAS,
        held: String = "all"
    ): AgentStep {
        store.texts[recipes] = text

        engine.reply = { messages ->
            val isQuestion = messages.first().text.startsWith(prefix = "Say how much")
            if (isQuestion) "{\"holds\": \"$held\"}" else written
        }

        val frogs = PlannedStep(
            kind = ActionKind.WRITE_FROM_NOTES,
            fields = mapOf(
                ActionField.TITLE to "Ranas",
                ActionField.TEXT to "lo que sé de las ranas"
            ),
            notes = listOf(recipes.value)
        )

        return check.stepOf(
            proposal = AgentProposal(steps = listOf(frogs)),
            unreadable = emptyList(),
            task = "crea una nota sobre ranas",
            vault = ProposalVault(
                path = VAULT,
                notes = listOf(entry(path = recipes.value)),
                openNote = null
            ),
            report = {}
        )
    }

    @Test
    fun `a note that only says the notes lack it is no card, and the web is offered for its subject`() =
        runTest {
            val end = endOf(
                written = "# Ranas\n\nNo se encuentra información sobre ranas en las notas proporcionadas.",
                held = "nothing"
            )

            assertEquals(
                expected = AgentStep.Finished(summary = "", isWebOffered = true),
                actual = end
            )
        }

    @Test
    fun `a note with what the notes say is still proposed`() = runTest {
        val end =
            endOf(written = "# Arepas\n\nCornmeal, water and salt, kneaded and grilled ([[Arepas]]).")

        assertIs<AgentStep.Proposed>(value = end)
    }

    // The developer, 2026-12-14: "No se ha encontrado información sobre el origen de las especies… Las notas
    // disponibles tratan sobre Qwen 4" was written as a note; the writer now says so in one word, whatever language.
    @Test
    fun `a note the writer says the notes hold nothing for is no card, whatever its words`() =
        runTest {
            assertEquals(
                expected = AgentStep.Finished(summary = "", isWebOffered = true),
                actual = endOf(written = AnswerPrompt.NOT_FOUND)
            )
        }

    // The developer, 2026-12-14: asked for a note on RAM prices, the turn read today's empty daily note and said it
    // could read no text in it, as of a scanned PDF. A note with nothing written holds nothing: the web is offered.
    @Test
    fun `a note written from an empty note is no card, and the web is offered`() = runTest {
        val end = endOf(written = "Prices of RAM in December 2026.", text = "")

        assertEquals(
            expected = AgentStep.Finished(summary = "", isWebOffered = true),
            actual = end
        )
    }

    private companion object {
        const val AREPAS = "# Arepas\n\nCornmeal, water and salt, kneaded and grilled."
    }
}
