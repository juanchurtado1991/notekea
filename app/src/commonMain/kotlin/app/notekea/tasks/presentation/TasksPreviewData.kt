package app.notekea.tasks.presentation

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.tasks.domain.TaskGroup
import app.notekea.tasks.domain.TaskList
import app.notekea.tasks.domain.TaskRow
import app.notekea.tasks.domain.TaskWhen

/** A few tasks for the Tasks tab's previews. */
internal object TasksPreviewData {
    private val LAUNCH = RelativePath("Projects/Notekea launch.md")

    val row = TaskRow(
        LAUNCH,
        NoteTask(
            3,
            30,
            "Write the announcement",
            false,
            "Launch plan",
            CalendarDate(2026, 10, 30)
        ),
        TaskWhen.OVERDUE
    )

    val state = TasksState(
        list = TaskList(
            listOf(
                TaskGroup.OfNote(LAUNCH, listOf(row), 1, 2)
            ),
            1,
            2,
            listOf("Projects"),
            listOf("launch")
        ),
        isLoading = false
    )
}
