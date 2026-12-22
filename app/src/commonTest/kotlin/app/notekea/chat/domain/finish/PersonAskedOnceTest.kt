package app.notekea.chat.domain.finish

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.TurnState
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

/**
 * Review of 2026-12-19, step 9: whether a request is about a private person was asked up to three times a turn. The
 * router's answer carries to the turn's end, and the end asks it only when nobody did, once.
 */
class PersonAskedOnceTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val arepas = RelativePath("Arepas.md")

    // A note about frogs the notes hold nothing for: no card, the web offered unless the person is private.
    @Test
    fun `the router's answer stands at the end, and the end asks only when the router did not`() = runTest {
        store.texts[arepas] = "# Arepas\n\nCornmeal, water and salt."

        engine.reply = { messages ->
            val isHeld = messages.first().text.startsWith("Say how much")
            if (isHeld) "{\"holds\": \"nothing\"}" else AnswerPrompt.NOT_FOUND
        }

        val ends = listOf(false to "no", null to "no", null to "yes").map { (routed, said) ->
            var asked = 0

            val end = endOf(routed) {
                asked++
                said == "yes"
            }

            listOf((end as AgentStep.Finished).isWebOffered, asked)
        }

        assertEquals(
            listOf(
                listOf<Any>(true, 0),
                listOf<Any>(true, 1),
                listOf<Any>(false, 1)
            ),
            ends
        )
    }

    private suspend fun endOf(
        aboutPerson: Boolean?,
        isAboutPerson: suspend (String) -> Boolean
    ): AgentStep {
        val turnEnd = TurnEnd(
            AgentFinalAnswer(engine),
            ProposalCheck(
                CheckPlanUseCase(),
                ComposeNotesUseCase(
                    engine,
                    cache,
                    GhostTextNotesReader()
                )
            ),
            ProposalReview(engine, GhostModelJson()),
            isAboutPerson
        )

        val task = "busca en internet sobre ranas y crea una nota"

        val state = TurnState(
            task,
            ActionContext("2026-12-19"),
            "",
            ToolRegistry(emptyList()),
            ToolContext(
                VAULT,
                listOf(entry(arepas.value)),
                task,
                null
            ),
            ContextBudget(
                engine,
                4_096,
                "",
                500
            ),
            isWeb = aboutPerson == false,
            aboutPerson = aboutPerson
        )

        state.turn.work.change(
            PlannedStep(
                ActionKind.WRITE_FROM_NOTES,
                mapOf(
                    ActionField.TITLE to "Ranas",
                    ActionField.TEXT to "lo que sé de las ranas"
                ),
                listOf(arepas.value)
            )
        )

        return turnEnd.unread(state, {})
    }
}
