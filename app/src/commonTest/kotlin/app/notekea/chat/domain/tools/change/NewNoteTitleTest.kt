package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlin.test.Test
import kotlin.test.assertEquals

/** A new note's title that says its folder too (dev, 2026-11-24): the note was created under a name no step found. */
class NewNoteTitleTest {
    private val notes = listOf("Diary/2026-11-10.md", "Music/Queen.md").map { entry(path = it) }

    private fun placed(
        title: String,
        folder: String? = null,
        kind: ActionKind = ActionKind.CREATE_NOTE
    ): List<String?> {
        val inFolder = folder?.let { mapOf(ActionField.FOLDER to it) }.orEmpty()

        val step = NewNoteTitle.placed(
            step = PlannedStep(
                kind = kind,
                fields = inFolder + (ActionField.TITLE to title)
            ),
            notes = notes
        )

        return listOf(step[ActionField.TITLE], step[ActionField.FOLDER])
    }

    @Test
    fun `a title with its folder is the title in that folder, written with it or alone`() {
        assertEquals(
            expected = List(size = 2) { listOf<String?>("2026-11-11", "Diary") },
            actual = listOf(
                placed(title = "Diary/2026-11-11", folder = "Diary"),
                placed(title = "Diary/2026-11-11")
            )
        )
    }

    @Test
    fun `a title whose first part is no folder, another folder asked for, and a change of no title stay as written`() {
        assertEquals(
            expected = listOf(
                listOf("AC/DC tabs", null),
                listOf("Diary/2026-11-11", "Music"),
                listOf<String?>("Diary/2026-11-11", null)
            ),
            actual = listOf(
                placed(title = "AC/DC tabs"),
                placed(title = "Diary/2026-11-11", folder = "Music"),
                placed(title = "Diary/2026-11-11", kind = ActionKind.RENAME)
            )
        )
    }

    // Practice 15 (2026-12-16): "Meetings/Stone and Co call" for a note in Meetings, a name the rename refuses.
    @Test
    fun `a rename's title written with the note's own folder is the title alone, another folder's stays`() {
        val titles = listOf(
            "Diary/2026-11-10" to "Diary/First day",
            "Queen" to "Music/Queen live",
            "Queen" to "Diary/Queen",
            "Queen" to "AC/DC",
            "Call" to "Meetings/Stone call"
        ).map { (note, title) ->
            NewNoteTitle.placed(
                step = PlannedStep(
                    kind = ActionKind.RENAME,
                    fields = mapOf(ActionField.NOTE to note, ActionField.TITLE to title)
                ),
                notes = notes + entry(path = "Work/Meetings/Call.md")
            )[ActionField.TITLE]
        }

        assertEquals(
            expected = listOf("First day", "Queen live", "Diary/Queen", "AC/DC", "Stone call"),
            actual = titles
        )
    }
}
