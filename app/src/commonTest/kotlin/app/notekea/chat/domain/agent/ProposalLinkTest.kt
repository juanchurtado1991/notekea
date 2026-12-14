package app.notekea.chat.domain.agent

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionProblem
import app.notekea.chat.domain.plan.CheckPlanUseCase
import app.notekea.chat.domain.plan.ComposeNotesUseCase
import app.notekea.chat.domain.plan.PlannedStep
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
 * "Linkea notas relacionadas" proposed "Reparación de iPhone → Precios de la RAM" and a note linked to itself (the
 * developer, 2026-12-14): a link the [LinkCheck] finds unrelated is left out, and none joins a note to itself.
 */
class ProposalLinkTest {
    private val store = FakeNoteContentStore()

    private fun checkWith(linkCheck: LinkCheck) = ProposalCheck(
        checkPlan = CheckPlanUseCase(),
        composeNotes = ComposeNotesUseCase(
            llmEngine = FakeLlmEngine(),
            noteTextCache = NoteTextCache(contentStore = store),
            notesReader = GhostTextNotesReader()
        ),
        linkCheck = linkCheck
    )

    private fun link(note: String, target: String) = PlannedStep(
        kind = ActionKind.LINK_NOTES,
        fields = mapOf(ActionField.NOTE to note, ActionField.TARGET to target)
    )

    private suspend fun endOf(
        linkCheck: LinkCheck
    ): AgentStep = checkWith(linkCheck = linkCheck).stepOf(
        proposal = AgentProposal(
            steps = listOf(
                link(note = "GPUs", target = "RAM"),
                link(note = "iPhone", target = "RAM"),
                link(note = "Especies", target = "Especies")
            )
        ),
        unreadable = emptyList(),
        task = "linkea notas relacionadas",
        vault = ProposalVault(
            path = VAULT,
            notes = listOf("GPUs.md", "RAM.md", "iPhone.md", "Especies.md").map {
                entry(path = it)
            },
            openNote = null
        ),
        report = {}
    )

    @Test
    fun `links between unrelated notes and to a note itself are left out`() = runTest {
        val related = setOf(RelativePath(value = "GPUs.md") to RelativePath(value = "RAM.md"))

        val end = endOf(
            linkCheck = { vault, note, target ->
                LinkCheck.NOT_ITSELF.isRelated(vault = vault, note = note, target = target) &&
                    (note to target in related || note.value == "Especies.md")
            }
        ) as AgentStep.Proposed

        assertEquals(
            expected = listOf<Any?>(listOf("GPUs.md" to "RAM.md"), ActionProblem.Unrelated),
            actual = listOf(
                end.steps.map {
                    it.notes.single().value to it.target?.value
                },
                end.leftOut
            )
        )
    }
}
