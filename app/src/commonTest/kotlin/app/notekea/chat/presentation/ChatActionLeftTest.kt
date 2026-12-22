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

    private val retro = RelativePath("Retro.md")
    private val archived = RelativePath("Archive/Retro.md")

    private fun proposed(vararg steps: ActionStep) = ChatAction(ActionStatus.PROPOSED, steps = steps.toList())

    @Test
    fun `a move or a rename left out leaves the later changes on the note where it is`() {
        val moved = proposed(
            ActionStep(ActionKind.MOVE, listOf(retro), target = RelativePath("Archive")),
            ActionStep(ActionKind.RENAME, listOf(archived), title = "Done"),
            ActionStep(ActionKind.ADD_TAG, listOf(RelativePath("Archive/Done.md")), tag = "done")
        )

        assertEquals(
            listOf(
                listOf(retro, RelativePath("Done.md")),
                listOf(retro, archived),
                listOf(retro, archived, RelativePath("Archive/Done.md"))
            ),
            listOf(
                moved.toggled(0),
                moved.toggled(1),
                moved.toggled(0).toggled(0)
            ).map { action -> action.chosen.map { it.notes.single() } }
        )
    }

    @Test
    fun `a folder's move left out leaves the changes of the notes in it where they are`() {
        val left = proposed(
            ActionStep(ActionKind.MOVE, folder = RelativePath("Ideas"), target = RelativePath("Archive")),
            ActionStep(ActionKind.ADD_TAG, listOf(RelativePath("Archive/Ideas/Soup.md")), tag = "done")
        ).toggled(0)

        assertEquals(
            listOf(RelativePath("Ideas/Soup.md")),
            left.chosen.single().notes
        )
    }

    @Test
    fun `a note not made leaves out its rename and what changes it under its new name`() {
        val renamed = proposed(
            ActionStep(ActionKind.CREATE_NOTE, title = "Summary"),
            ActionStep(ActionKind.RENAME, listOf(summary), title = "Report"),
            ActionStep(ActionKind.ADD_TAG, listOf(RelativePath("Report.md")), tag = "work")
        )

        assertEquals(
            listOf(setOf(0, 1, 2), setOf(1)),
            listOf(0, 1).map { renamed.toggled(it).left }
        )

        assertEquals(
            listOf(summary),
            renamed
                .toggled(1)
                .chosen
                .last()
                .notes
        )
    }

    @Test
    fun `a change of a note before another takes its name does not need the new one`() {
        val swapped = proposed(
            ActionStep(ActionKind.TRASH, listOf(summary)),
            ActionStep(ActionKind.CREATE_NOTE, title = "Summary")
        )

        assertEquals(setOf(1), swapped.toggled(1).left)
    }
}
