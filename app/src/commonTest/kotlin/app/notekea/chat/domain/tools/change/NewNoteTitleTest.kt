package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlin.test.Test
import kotlin.test.assertEquals

/** A new note's title that says its folder too. */
class NewNoteTitleTest {
    private val notes = listOf("Diary/2026-11-10.md", "Music/Queen.md").map { entry(it) }

    private fun placed(
        title: String,
        folder: String? = null,
        kind: ActionKind = ActionKind.CREATE_NOTE
    ): List<String?> {
        val inFolder = folder?.let { mapOf(ActionField.FOLDER to it) }.orEmpty()

        val step = NewNoteTitle.placed(
            PlannedStep(
                kind,
                inFolder + (ActionField.TITLE to title)
            ),
            notes
        )

        return listOf(step[ActionField.TITLE], step[ActionField.FOLDER])
    }

    @Test
    fun `a title with its folder is the title in that folder, written with it or alone`() {
        assertEquals(
            List(2) { listOf<String?>("2026-11-11", "Diary") },
            listOf(
                placed("Diary/2026-11-11", "Diary"),
                placed("Diary/2026-11-11")
            )
        )
    }

    @Test
    fun `a title written with the end of a folder's path is the title in that folder`() {
        assertEquals(
            listOf<String?>("Ideas", "Projects/Web"),
            NewNoteTitle
                .placed(
                    PlannedStep(ActionKind.CREATE_NOTE, mapOf(ActionField.TITLE to "Projects/Web/Ideas")),
                    listOf(entry("Work/Projects/Web/Site.md"))
                ).let { listOf(it[ActionField.TITLE], it[ActionField.FOLDER]) }
        )
    }

    @Test
    fun `a new title written with the note's own folder is the title alone, however its accents are written`() {
        val step = PlannedStep(
            ActionKind.RENAME,
            mapOf(ActionField.NOTE to "Caf\u00E9", ActionField.TITLE to "M\u00E9xico/Oaxaca")
        )

        val renamed = NewNoteTitle.placed(step, listOf(entry("Trips/Me\u0301xico/Cafe\u0301.md")))

        assertEquals("Oaxaca", renamed[ActionField.TITLE])
    }

    @Test
    fun `a title whose first part is no folder, another folder asked for, and a change of no title stay as written`() {
        assertEquals(
            listOf(
                listOf("AC/DC tabs", null),
                listOf("Diary/2026-11-11", "Music"),
                listOf<String?>("Diary/2026-11-11", null)
            ),
            listOf(
                placed("AC/DC tabs"),
                placed("Diary/2026-11-11", "Music"),
                placed("Diary/2026-11-11", kind = ActionKind.RENAME)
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
                    ActionKind.RENAME,
                    mapOf(ActionField.NOTE to note, ActionField.TITLE to title)
                ),
                notes = notes + entry("Work/Meetings/Call.md")
            )[ActionField.TITLE]
        }

        assertEquals(
            listOf("First day", "Queen live", "Diary/Queen", "AC/DC", "Stone call"),
            titles
        )
    }
}
