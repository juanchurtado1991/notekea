package app.notekea.chat.domain.actions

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

}
