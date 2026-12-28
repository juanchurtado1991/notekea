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
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A link the [LinkCheck] finds unrelated is left out, and none joins a note to itself. */
class ProposalLinkTest {
    private val store = FakeNoteContentStore()

    private fun checkWith(linkCheck: LinkCheck) = ProposalCheck(
        CheckPlanUseCase(),
        ComposeNotesUseCase(
            FakeLlmEngine(),
            NoteTextCache(store),
            GhostTextNotesReader()
        ),
        linkCheck
    )

    private fun link(note: String, target: String) = PlannedStep(
        ActionKind.LINK_NOTES,
        mapOf(ActionField.NOTE to note, ActionField.TARGET to target)
    )

    private suspend fun endOf(
        linkCheck: LinkCheck,
        task: String = "linkea notas relacionadas",
        links: List<PlannedStep> = listOf(
            link("GPUs", "RAM"),
            link("iPhone", "RAM"),
            link("Especies", "Especies")
        ),
        openNote: RelativePath? = null
    ): AgentStep = checkWith(linkCheck = linkCheck).stepOf(
        AgentProposal(steps = links),
        emptyList(),
        TurnTask(task),
        ProposalVault(
            VAULT,
            listOf("GPUs.md", "RAM.md", "iPhone.md", "Especies.md").map {
                entry(it)
            },
            openNote
        ),
        {}
    )

    @Test
    fun `links between unrelated notes and to a note itself are left out`() = runTest {
        val related = setOf(RelativePath(value = "GPUs.md") to RelativePath("RAM.md"))

        val end = endOf(
            linkCheck = { vault, note, target ->
                LinkCheck.NOT_ITSELF.isRelated(vault, note, target) &&
                    (note to target in related || note.value == "Especies.md")
            }
        ) as AgentStep.Proposed

        assertEquals(
            listOf<Any?>(listOf("GPUs.md" to "RAM.md"), listOf(ActionProblem.Unrelated)),
            listOf(
                end.steps.map {
                    it.notes.single().value to it.target?.value
                },
                end.leftOut
            )
        )
    }

    // "Link iPhone with RAM" was left out as unrelated in meaning, though the person names both notes.
    @Test
    fun `a link the person asks for by both names is made, one the model chose is still checked`() = runTest {
        val iPhone = RelativePath("iPhone.md")

        suspend fun isMade(task: String, link: PlannedStep, openNote: RelativePath? = null): Boolean = endOf(
            linkCheck = { _, _, _ -> false },
            task = task,
            links = listOf(link),
            openNote = openNote
        ) is AgentStep.Proposed

        assertEquals(
            listOf(true, true, false, false, false),
            listOf(
                isMade("link iphone with \"RAM\"", link("iPhone", "RAM")),
                isMade("link this note to RAM", link("iPhone", "RAM"), iPhone),
                isMade("link iPhone to what is related", link("iPhone", "RAM")),
                isMade("link iPhone to my program notes", link("iPhone", "RAM")),
                isMade("link RAM to RAM", link("RAM", "RAM"))
            )
        )
    }
}
