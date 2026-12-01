package app.notekea.chat.domain.loop.end

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.loop.TurnState
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.ToolRegistry
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The notes of a change to many the model marks as not asked, taken out before the card, and only those. */
class ProposalReviewTest {
    private val engine = FakeLlmEngine()
    private val review = ProposalReview(llmEngine = engine, modelJson = GhostModelJson())

    // The code review of 2026-12-01: every note not yet in the vault was one, so one marked "no" took out them all.
    @Test
    fun `a new note marked no is taken out alone, the new notes marked yes stay`() = runTest {
        engine.reply = { "{\"N1\":\"no\",\"N2\":\"yes\"}" }

        val state = stateOf(task = "create Trip ideas and Packing list, and tag them lisbon")

        listOf("Trip ideas", "Packing list").forEach {
            state.turn.work.change(
                step = PlannedStep(
                    kind = ActionKind.CREATE_NOTE,
                    fields = mapOf(ActionField.TITLE to it)
                )
            )
        }

        state.turn.work.change(
            step = PlannedStep(
                kind = ActionKind.ADD_TAG,
                fields = mapOf(ActionField.TAG to "lisbon"),
                notes = listOf("Trip ideas", "Packing list")
            )
        )

        val isCut = review.review(state = state, found = emptyList())

        assertEquals(
            expected = listOf<Any>(true, listOf("Packing list")),
            actual = listOf(
                isCut,
                state.turn.work.changes.single { it.kind == ActionKind.ADD_TAG }.notes
            )
        )
    }

    private fun stateOf(task: String): TurnState = TurnState(
        task = task,
        context = ActionContext(today = "2026-12-01"),
        system = "",
        tools = ToolRegistry(tools = emptyList()),
        turn = ToolContext(
            vaultPath = VAULT,
            notes = listOf(entry(path = "Home.md")),
            task = task,
            openNote = null
        ),
        budget = ContextBudget(llmEngine = engine, tokens = 4_096, fixed = "", replyTokens = 500)
    )
}
