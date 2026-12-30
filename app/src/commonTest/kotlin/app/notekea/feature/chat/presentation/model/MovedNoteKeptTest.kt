package app.notekea.feature.chat.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.conversation.ProposedChange
import kotlin.test.Test
import kotlin.test.assertEquals

class MovedNoteKeptTest {
    private val ideas = RelativePath("Work/Ideas.md")

    private val steps = listOf(
        ActionStep(ActionKind.ADD_TAG, listOf(ideas), tag = "plan"),
        ActionStep(ActionKind.MOVE, listOf(ideas), target = RelativePath("Archive")),
        ActionStep(ActionKind.MOVE, folder = RelativePath("Archive"), target = RelativePath("Old"))
    )

    private fun notesOf(status: ActionStatus): List<List<RelativePath>> = changesOf(status, steps).map { it.notes }

    private fun changesOf(status: ActionStatus, steps: List<ActionStep>): List<ProposedChange> {
        val entry = ChatEntry(
            1,
            "tag my ideas and archive them",
            ChatScope.VAULT,
            ChatStep.WRITING,
            "",
            emptyList(),
            null,
            TurnOutcome.ACTED,
            null,
            ChatAction(status, steps = steps)
        )

        return entry
            .toTurn()
            .proposal
            ?.changes
            .orEmpty()
    }

    @Test
    fun `once done, a note is where the plan left it, its folder moved too`() {
        val there = listOf(RelativePath("Old/Archive/Ideas.md"))
        assertEquals(listOf(there, there, emptyList()), notesOf(ActionStatus.DONE))
    }

    @Test
    fun `waiting, cancelled or undone, a note is where it was`() {
        val before = listOf(listOf(ideas), listOf(ideas), emptyList())

        val kept = listOf(ActionStatus.PROPOSED, ActionStatus.CANCELLED, ActionStatus.UNDONE).map { notesOf(it) }
        assertEquals(List(kept.size) { before }, kept)
    }

    @Test
    fun `a note made is kept by its file, where the plan left it`() {
        val made = listOf(
            ActionStep(ActionKind.CREATE_NOTE, title = "Plan: May", folder = RelativePath("Work")),
            ActionStep(ActionKind.MOVE, folder = RelativePath("Work"), target = RelativePath("Old"))
        )

        assertEquals(
            listOf(RelativePath("Work/Plan May.md"), RelativePath("Old/Work/Plan May.md")),
            listOf(ActionStatus.PROPOSED, ActionStatus.DONE).map { changesOf(it, made).first().made.single() }
        )
    }
}
