package app.notekea.shell.data

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.agent.AgentProposal
import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.agent.ProposalCheck
import app.notekea.chat.domain.agent.ProposalVault
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.CheckPlanUseCase
import app.notekea.chat.domain.plan.ComposeNotesUseCase
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out 16, 2026-12-17: a card added a recipe's ingredients to Café con leche and then wrote the note again, and Do
 * it wrote nothing, the note changed by the card's own first step. A whole rewrite takes in the text added before it
 * and is the card's one change of the note; any other change of the note goes on it after the rewrite.
 */
class CardRewriteTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store
    private val engine = FakeLlmEngine()
    private val notes = listOf(entry(path = CAFE.value))

    private val check = ProposalCheck(
        checkPlan = CheckPlanUseCase(),
        composeNotes = ComposeNotesUseCase(
            llmEngine = engine,
            noteTextCache = NoteTextCache(contentStore = store),
            notesReader = GhostTextNotesReader()
        )
    )

    private fun stepOf(kind: ActionKind, vararg fields: Pair<ActionField, String>) = PlannedStep(
        kind = kind,
        fields = mapOf(ActionField.NOTE to "Café con leche", *fields)
    )

    // The card the steps make, and the note after its Do it.
    private suspend fun doneOf(vararg steps: PlannedStep): List<Any?> {
        val proposed = check.stepOf(
            proposal = AgentProposal(steps = steps.toList()),
            unreadable = emptyList(),
            task = "add the ingredients to Café con leche and make it a recipe",
            vault = ProposalVault(path = ChatRunnerFixture.VAULT, notes = notes, openNote = null),
            report = {}
        ) as AgentStep.Proposed

        val done = fixture.run(notes, *proposed.steps.toTypedArray())

        return listOf(proposed.steps.map { it.kind }, done is Outcome.Success, store.texts[CAFE])
    }

    @Test
    fun `text added before a rewrite of its note is written in it, one change of the note`() =
        runTest {
            store.texts[CAFE] = NOTE
            engine.reply = { RECIPE }

            val done = doneOf(
                stepOf(ActionKind.APPEND_TEXT, ActionField.TEXT to ADDED),
                stepOf(ActionKind.REWRITE_NOTE, ActionField.TEXT to "make it a recipe")
            )

            assertEquals(
                expected = listOf(listOf(ActionKind.REWRITE_NOTE), true, "$RECIPE\n"),
                actual = done
            )
        }

    @Test
    fun `a line changed before a rewrite of its note is changed after it`() = runTest {
        store.texts[CAFE] = "$NOTE\n- Hot milk\n"
        engine.reply = { "$NOTE\n## Milk\n\n- Hot milk" }

        val done = doneOf(
            stepOf(
                ActionKind.CHANGE_LINE,
                ActionField.LINE to "- Hot milk",
                ActionField.TEXT to "Cold milk"
            ),
            stepOf(ActionKind.REWRITE_NOTE, ActionField.TEXT to "tidy it")
        )

        assertEquals(
            expected = listOf(
                listOf(ActionKind.REWRITE_NOTE, ActionKind.CHANGE_LINE),
                true,
                "$NOTE\n## Milk\n\n- Cold milk\n"
            ),
            actual = done
        )
    }

    private companion object {
        val CAFE = RelativePath(value = "Recipes/Café con leche.md")

        const val ADDED = "Coffee and hot milk, half and half. Pour the milk over the coffee."

        const val NOTE = "# Café con leche\n\nMornings in Lisbon taste like this too.\n"

        const val RECIPE = NOTE + "\n## Ingredients\n\n- Coffee and hot milk, half and half.\n\n" +
            "## Steps\n\n- Pour the milk over the coffee."
    }
}
