package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlannedStep
import kotlin.test.Test
import kotlin.test.assertEquals

class WaitingChangesTest {
    private val notes = listOf("Inbox/Ana.md", "Inbox/Ben.md", "Archive/Old.md").map { entry(it) }

    private fun lostOf(waiting: List<ActionStep>, vararg changes: PlannedStep): String {
        val state = RulesOfApp.stateOf("and tag it", emptyList(), notes, waiting = waiting)
        changes.forEach { state.turn.work.change(it) }

        return WaitingChanges
            .heldOf(state)
            .orEmpty()
            .substringAfter("also holds ")
            .substringBefore(". Add it too")
    }

    private fun planned(kind: ActionKind, note: String, vararg fields: Pair<ActionField, String>) =
        PlannedStep(kind, fields.toMap(), listOf(note).filter { it.isNotEmpty() })

    @Test
    fun `every kind of change that waits is told of when the new card lacks it`() {
        val archive = RelativePath("Archive")

        val waiting = listOf(
            ActionStep(ActionKind.MOVE, listOf(ANA), target = archive),
            ActionStep(ActionKind.RENAME, listOf(BEN), title = "Benito"),
            ActionStep(ActionKind.TRASH, listOf(OLD)),
            ActionStep(ActionKind.LINK_NOTES, listOf(ANA), target = BEN),
            ActionStep(ActionKind.CHANGE_LINE, listOf(ANA), line = "two", text = "three"),
            ActionStep(ActionKind.CREATE_NOTE, title = "Plan", folder = archive)
        )

        assertEquals(
            "move Inbox/Ana, Archive; rename Inbox/Ben, Benito; trash Archive/Old; link Inbox/Ana, Inbox/Ben; " +
                "change_line Inbox/Ana, two, three; create_note, Plan, Archive",
            lostOf(waiting, planned(ActionKind.ADD_TAG, "Inbox/Ana", ActionField.TAG to "late"))
        )
    }

    @Test
    fun `the same words under another heading are another change when the first is there too`() {
        fun tick(section: String) = ActionStep(ActionKind.COMPLETE_TASK, listOf(ANA), text = "Call", section = section)

        fun ticked(section: String) = planned(
            ActionKind.COMPLETE_TASK,
            "",
            ActionField.NOTE to "Inbox/Ana",
            ActionField.TEXT to "Call",
            ActionField.SECTION to section
        )

        assertEquals(
            listOf("complete_task Inbox/Ana, Work, Call", ""),
            listOf(
                lostOf(listOf(tick("Home"), tick("Work")), ticked("Home")),
                lostOf(listOf(tick("Home"), tick("Work")), ticked("Home"), ticked("Work"))
            )
        )
    }

    @Test
    fun `a change corrected stands for the one it is most like, and the other is the one lost`() {
        fun task(text: String, due: String) = ActionStep(ActionKind.ADD_TASK, listOf(ANA), text = text, due = due)

        val corrected = planned(
            ActionKind.ADD_TASK,
            "Inbox/Ana",
            ActionField.TEXT to "Pay",
            ActionField.DUE to "2027-01-09"
        )

        assertEquals(
            "add_task Inbox/Ana, Call, 2027-01-02",
            lostOf(listOf(task("Call", "2027-01-02"), task("Pay", "2027-01-02")), corrected)
        )
    }

    @Test
    fun `a new note of the same title, written from notes, is the one that waits`() {
        assertEquals(
            "",
            lostOf(
                listOf(ActionStep(ActionKind.CREATE_NOTE, title = "Plan")),
                planned(
                    ActionKind.WRITE_FROM_NOTES,
                    "Inbox/Ana",
                    ActionField.TITLE to "Plan",
                    ActionField.TEXT to "What Ana said"
                )
            )
        )
    }

    @Test
    fun `a change that shares only its day, its heading or its folder with the one that waits is another`() {
        fun task(due: String? = null, section: String? = null) =
            listOf(ActionStep(ActionKind.ADD_TASK, listOf(ANA), text = "Call", due = due, section = section))

        val inbox = RelativePath("Inbox")
        val pay = ActionField.TEXT to "Pay"

        assertEquals(
            listOf(
                "add_task Inbox/Ana, Call, 2027-01-02",
                "add_task Inbox/Ana, Home, Call",
                "create_note, Plan, Inbox",
                "clip, Inbox, https://a.org"
            ),
            listOf(
                lostOf(
                    task(due = "2027-01-02"),
                    planned(ActionKind.ADD_TASK, "Inbox/Ana", pay, ActionField.DUE to "2027-01-02")
                ),
                lostOf(
                    task(section = "Home"),
                    planned(ActionKind.ADD_TASK, "Inbox/Ana", pay, ActionField.SECTION to "Home")
                ),
                lostOf(
                    listOf(ActionStep(ActionKind.CREATE_NOTE, title = "Plan", folder = inbox)),
                    planned(
                        ActionKind.CREATE_NOTE,
                        "",
                        ActionField.TITLE to "Shopping",
                        ActionField.FOLDER to "Inbox"
                    )
                ),
                lostOf(
                    listOf(ActionStep(ActionKind.CLIP_URL, url = "https://a.org", folder = inbox)),
                    planned(ActionKind.CLIP_URL, "", ActionField.URL to "https://b.org")
                )
            )
        )
    }

    @Test
    fun `a change whose name only holds that of the one that waits is told of, as it may be another`() {
        assertEquals(
            listOf("add_tag Inbox/Ana, work", "add_task Inbox/Ana, Call", "create_note, Plan"),
            listOf(
                lostOf(
                    listOf(ActionStep(ActionKind.ADD_TAG, listOf(ANA), tag = "work")),
                    planned(ActionKind.ADD_TAG, "Inbox/Ana", ActionField.TAG to "work/urgent")
                ),
                lostOf(
                    listOf(ActionStep(ActionKind.ADD_TASK, listOf(ANA), text = "Call")),
                    planned(ActionKind.ADD_TASK, "Inbox/Ana", ActionField.TEXT to "Call Ana")
                ),
                lostOf(
                    listOf(ActionStep(ActionKind.CREATE_NOTE, title = "Plan")),
                    planned(ActionKind.CREATE_NOTE, "", ActionField.TITLE to "Travel plan")
                )
            )
        )
    }

    @Test
    fun `text that holds all the waiting one loses nothing of it, and text that lacks some does`() {
        fun lostTo(waiting: String, text: String) = lostOf(
            listOf(ActionStep(ActionKind.APPEND_TEXT, listOf(ANA), text = waiting)),
            planned(ActionKind.APPEND_TEXT, "Inbox/Ana", ActionField.TEXT to text)
        )

        assertEquals(
            listOf("", "append Inbox/Ana, whole milk"),
            listOf(lostTo("milk", "whole milk"), lostTo("whole milk", "milk"))
        )
    }

    @Test
    fun `where and when choose between several of one name`() {
        val waiting = listOf("Home", "Work").map {
            ActionStep(ActionKind.ADD_TASK, listOf(ANA), text = "Call", section = it)
        }

        val dated = planned(
            ActionKind.ADD_TASK,
            "Inbox/Ana",
            ActionField.TEXT to "Call",
            ActionField.SECTION to "Work",
            ActionField.DUE to "2027-01-09"
        )

        assertEquals("add_task Inbox/Ana, Home, Call", lostOf(waiting, dated))
    }

    @Test
    fun `a line or a property of a note changed again is the change that waits, corrected`() {
        val waiting = listOf(
            ActionStep(ActionKind.CHANGE_LINE, listOf(ANA), line = "two", text = "three"),
            ActionStep(ActionKind.SET_PROPERTY, listOf(ANA), property = "rating", value = "4")
        )

        assertEquals(
            "",
            lostOf(
                waiting,
                planned(
                    ActionKind.CHANGE_LINE,
                    "",
                    ActionField.NOTE to "Inbox/Ana",
                    ActionField.LINE to "two",
                    ActionField.TEXT to "four"
                ),
                planned(
                    ActionKind.SET_PROPERTY,
                    "Inbox/Ana",
                    ActionField.PROPERTY to "rating",
                    ActionField.VALUE to "5"
                )
            )
        )
    }

    @Test
    fun `a note has one name and one folder, so another one of them is the change that waits, corrected`() {
        val waiting = listOf(
            ActionStep(ActionKind.RENAME, listOf(BEN), title = "Benito"),
            ActionStep(ActionKind.MOVE, listOf(ANA), target = RelativePath("Archive"))
        )

        assertEquals(
            "",
            lostOf(
                waiting,
                planned(ActionKind.RENAME, "Inbox/Ben", ActionField.TITLE to "Benjamin"),
                planned(ActionKind.MOVE, "Inbox/Ana", ActionField.TARGET to "Inbox")
            )
        )
    }

    @Test
    fun `only the notes a change no longer reaches are told of, however its steps are split`() {
        val waiting = listOf(ActionStep(ActionKind.ADD_TAG, listOf(ANA, BEN, OLD), tag = "late"))
        val late = ActionField.TAG to "late"

        assertEquals(
            listOf("add_tag Archive/Old, late", ""),
            listOf(
                lostOf(
                    waiting,
                    planned(ActionKind.ADD_TAG, "Inbox/Ana", late),
                    planned(ActionKind.ADD_TAG, "Inbox/Ben", late)
                ),
                lostOf(waiting, PlannedStep(ActionKind.ADD_TAG, mapOf(late), notes.map { it.file.path.bare() }))
            )
        )
    }

    private companion object {
        val ANA = RelativePath("Inbox/Ana.md")
        val BEN = RelativePath("Inbox/Ben.md")
        val OLD = RelativePath("Archive/Old.md")
    }
}
