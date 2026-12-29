package app.notekea.chat.domain.finish

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A link the chat proposes is made between any two notes, and none joins a note to itself. */
class ProposalLinkTest {
    private val check = ProposalCheck(
        CheckPlanUseCase(),
        ComposeNotesUseCase(
            FakeLlmEngine(),
            NoteTextCache(FakeNoteContentStore()),
            GhostTextNotesReader()
        )
    )

    private fun link(note: String, target: String) = PlannedStep(
        ActionKind.LINK_NOTES,
        mapOf(ActionField.NOTE to note, ActionField.TARGET to target)
    )

    // Until 2026-12-29 two notes far apart in the index's meaning lost their link: the card shows it, and the person
    // leaves out the ones they do not want.
    @Test
    fun `a link between notes of any two subjects is proposed, and one of a note to itself is left out`() = runTest {
        val end = check.stepOf(
            AgentProposal(steps = listOf(link("GPUs", "RAM"), link("iPhone", "RAM"), link("Especies", "Especies"))),
            emptyList(),
            TurnTask("linkea notas relacionadas"),
            ProposalVault(
                VAULT,
                listOf("GPUs.md", "RAM.md", "iPhone.md", "Especies.md").map { entry(it) },
                null
            ),
            {}
        ) as AgentStep.Proposed

        assertEquals(
            listOf("GPUs.md" to "RAM.md", "iPhone.md" to "RAM.md") to listOf<ActionProblem>(ActionProblem.LinkToItself),
            end.steps.map { it.notes.single().value to it.target?.value } to end.leftOut
        )
    }
}
