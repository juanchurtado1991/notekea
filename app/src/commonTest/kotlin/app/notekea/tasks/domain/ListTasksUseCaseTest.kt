package app.notekea.tasks.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlin.test.Test
import kotlin.test.assertEquals

/** What the Tasks tab lists. */
class ListTasksUseCaseTest {
    private val list = ListTasksUseCase()

    private fun titles(result: TaskList): List<Pair<Any, List<String>>> = result.groups.map { group ->
        val title: Any = if (group is TaskGroup.OfDate) group.date else (group as TaskGroup.OfNote).path.name

        title to group.rows.map { it.task.text }
    }

    @Test
    fun `by note lists open tasks in name order, each note's in its order, and counts the done ones`() {
        val result = list(TaskView(), NOTES, TODAY)

        assertEquals(
            listOf<Pair<Any, List<String>>>(
                "Launch.md" to listOf("Old", "Now", "Soon", "Far", "Whenever"),
                "Trip.md" to listOf("Book")
            ),
            titles(result)
        )

        assertEquals(
            6 to 7,
            result.open to result.total
        )
    }

    @Test
    fun `a note's card counts its done tasks though they are hidden, and each task knows when it is due`() {
        val launch = list(TaskView(), NOTES, TODAY).groups.first() as TaskGroup.OfNote

        assertEquals(
            Triple(
                1,
                6,
                listOf(
                    TaskWhen.OVERDUE,
                    TaskWhen.TODAY,
                    TaskWhen.THIS_WEEK,
                    TaskWhen.LATER,
                    TaskWhen.NO_DATE
                )
            ),
            Triple(launch.done, launch.total, launch.rows.map { it.due })
        )
    }

    @Test
    fun `by date splits overdue, today, this week, later and no date, with the done ones last`() {
        val result = list(
            TaskView(TaskGrouping.DATE, showsDone = true),
            NOTES,
            TODAY
        )

        assertEquals(
            listOf<Pair<Any, List<String>>>(
                TaskWhen.OVERDUE to listOf("Old"),
                TaskWhen.TODAY to listOf("Now"),
                TaskWhen.THIS_WEEK to listOf("Soon"),
                TaskWhen.LATER to listOf("Far"),
                TaskWhen.NO_DATE to listOf("Whenever", "Book"),
                TaskWhen.DONE to listOf("Finished")
            ),
            titles(result)
        )
    }

    @Test
    fun `a folder or a tag limits the tasks and their count, and what can be chosen stays`() {
        val inFolder = list(TaskView(folder = "Travel"), NOTES, TODAY)
        val tagged = list(TaskView(tag = "work"), NOTES, TODAY)

        assertEquals(
            listOf("Book"),
            inFolder.groups.flatMap { g ->
                g.rows.map { it.task.text }
            }
        )

        assertEquals(
            1 to 1,
            inFolder.open to inFolder.total
        )

        assertEquals(
            5 to 6,
            tagged.open to tagged.total
        )

        assertEquals(
            listOf("Projects", "Travel"),
            inFolder.folders
        )

        assertEquals(listOf("work"), inFolder.tags)
    }

    @Test
    fun `a tag limit takes the tags nested under it, whatever their case`() {
        val nested = note(
            "Inbox.md",
            listOf(task("Nested")),
            listOf("Work/Urgent")
        )

        val result = list(TaskView(tag = "work"), listOf(nested), TODAY)

        assertEquals(1, result.total)
    }

    @Test
    fun `no note with tasks is no group`() {
        val result = list(TaskView(), listOf(note("Empty.md")), TODAY)
        assertEquals(TaskList(), result)
    }

    private companion object {
        val TODAY = CalendarDate(2026, 11, 6)

        fun task(text: String, days: Long? = null, isDone: Boolean = false) = NoteTask(
            text.length,
            text.length + 1,
            text,
            isDone,
            date = days?.let { TODAY.plusDays(it) }
        )

        fun note(
            path: String,
            tasks: List<NoteTask> = emptyList(),
            tags: List<String> = emptyList()
        ) = NoteEntry(
            NoteFile(RelativePath(path), null, null),
            NoteMetadata.NONE.copy(tags, tasks = tasks)
        )

        val NOTES = listOf(
            note("Travel/Trip.md", listOf(task("Book"))),
            note(
                "Projects/Launch.md",
                tags = listOf("work"),
                tasks = listOf(
                    task(
                        "Old",
                        -1
                    ),
                    task("Now", 0),
                    task("Soon", 7),
                    task("Far", 8),
                    task("Whenever"),
                    task(
                        "Finished",
                        -9,
                        true
                    )
                )
            )
        )
    }
}
