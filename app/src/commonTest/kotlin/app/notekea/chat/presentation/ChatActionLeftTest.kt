package app.notekea.chat.presentation

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** A change left out of the card takes with it those that need what it makes. */
class ChatActionLeftTest {
    private val home = RelativePath("Home.md")
    private val summary = RelativePath("Summary.md")
    private val chart = RelativePath("Charts/Plan.canvas")

    private val action = ChatAction(
        ActionStatus.PROPOSED,
        steps = listOf(
            ActionStep(ActionKind.CREATE_NOTE, title = "Summary"),
            ActionStep(ActionKind.ADD_TAG, listOf(summary), tag = "work"),
            ActionStep(ActionKind.LINK_NOTES, listOf(home), target = summary),
            ActionStep(ActionKind.BOOKMARK, listOf(home)),
            ActionStep(ActionKind.CREATE_CHART, title = "Plan", content = listOf(NoteDraft(chart, "{}"))),
            ActionStep(ActionKind.LINK_NOTES, listOf(home), target = chart)
        )
    )

    @Test
    fun `a note or a chart left out leaves out what changes it or links to it`() {
        assertEquals(
            listOf(setOf(0, 1, 2), setOf(1), setOf(4, 5)),
            listOf(0, 1, 4).map { action.toggled(it).left }
        )
    }

    @Test
    fun `a change ticked again brings back the note it needs, and a note alone comes back alone`() {
        val left = action.toggled(0)

        assertEquals(
            listOf(setOf(2), setOf(1, 2)),
            listOf(1, 0).map { left.toggled(it).left }
        )
    }
}
