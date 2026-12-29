package app.notekea.chat.domain.finish

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The notes of a change to many the model marks as not asked, taken out before the card, and only those. */
class ProposalReviewTest {
    private val engine = FakeLlmEngine()
    private val review = ProposalReview(engine, GhostModelJson())

    // The code review of 2026-12-01: every note not yet in the vault was one, so one marked "no" took out them all.
    @Test
    fun `a new note marked no is taken out alone, the new notes marked yes stay`() = runTest {
        engine.reply = { "{\"N1\":\"no\",\"N2\":\"yes\"}" }

        val state = stateOf("create Trip ideas and Packing list, and tag them lisbon")

        listOf("Trip ideas", "Packing list").forEach {
            state.turn.work.change(
                PlannedStep(
                    ActionKind.CREATE_NOTE,
                    mapOf(ActionField.TITLE to it)
                )
            )
        }

        state.turn.work.change(
            PlannedStep(
                ActionKind.ADD_TAG,
                mapOf(ActionField.TAG to "lisbon"),
                listOf("Trip ideas", "Packing list")
            )
        )

        val dropped = review.review(state, emptyList())

        assertEquals(
            listOf(listOf("Trip ideas"), listOf("Packing list")),
            listOf(
                dropped,
                state.turn.work.changes
                    .single { it.kind == ActionKind.ADD_TAG }
                    .notes
            )
        )
    }

    private fun stateOf(task: String): TurnState = TurnState(
        ActionContext("2026-12-01"),
        "",
        ToolRegistry(emptyList()),
        ToolContext(
            VAULT,
            listOf(entry("Home.md")),
            TurnTask(task),
            null
        ),
        ContextBudget(engine, 4_096, "", 500)
    )
}
