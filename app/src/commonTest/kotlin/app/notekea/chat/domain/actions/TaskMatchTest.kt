package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlin.test.Test
import kotlin.test.assertEquals

/** A task's words read plainly, its Markdown left out, to find the task a step names. */
class TaskMatchTest {
    // The sixth review of 2026-12-20: a run of `_` is dropped whole, as InlineMarks.dropped drops it; one `_` was left.
    @Test
    fun `a task's marks are dropped whole, a run of underscores too`() {
        assertEquals(
            listOf("fill the form", "pay rent", "call mom"),
            listOf("Fill the ___ form", "**Pay** ~~rent~~", "`Call` ==mom==").map {
                TaskMatch.plain(it)
            }
        )
    }

    @Test
    fun `the task exactly as written is the one meant among those alike but for their dates`() {
        val tasks = listOf("Pay rent 📅 2026-12-01", "Pay rent 📅 2027-01-01").map { NoteTask(0, 0, it, false) }

        assertEquals(
            TaskMatch.One(tasks.last()),
            TaskMatch.of(tasks, "Pay rent 📅 2027-01-01")
        )
    }

    @Test
    fun `a note's tasks are those the plan's line changes leave`() {
        val note = RelativePath("Home.md")
        val tasks = listOf("Call mom", "Buy milk", "Pay rent").map { NoteTask(0, 0, it, false) }
        val held = listOf(entry(note.value, metadata = NoteMetadata.NONE.copy(tasks = tasks)))

        val before = listOf(
            ActionStep(ActionKind.CHANGE_LINE, listOf(note), line = "- [ ] Call mom", text = "- [ ] Call mom tonight"),
            ActionStep(ActionKind.REMOVE_LINE, listOf(note), line = "- [ ] Buy milk"),
            ActionStep(ActionKind.ADD_TASK, listOf(note), text = "Water the plants")
        )

        assertEquals(
            listOf("Call mom tonight", "Pay rent", "Water the plants"),
            TaskMatch.tasksOf(note, held, before).map { it.text }
        )
    }
}
