package app.notekea.feature.chat.domain.finish

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.data.GhostTextNotesReader
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.CheckPlanUseCase
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.writing.ComposeNotesUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ProposalLinkTest {
    private val check = ProposalCheck(
        CheckPlanUseCase(),
        ComposeNotesUseCase(
            FakeLlmEngine(),
            NoteTextCache(FakeNoteContentStore()),
            GhostTextNotesReader(),
            GhostModelJson()
        )
    )

    private fun link(note: String, target: String) = PlannedStep(
        ActionKind.LINK_NOTES,
        mapOf(ActionField.NOTE to note, ActionField.TARGET to target)
    )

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
