package app.notekea.feature.tasks.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.feature.tasks.domain.TaskGroup
import app.notekea.feature.tasks.domain.TaskList
import app.notekea.feature.tasks.domain.TaskRow
import app.notekea.feature.tasks.domain.TaskWhen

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
            listOf(TaskGroup.OfNote(LAUNCH, listOf(row), 1, 2)),
            1,
            2,
            listOf("Projects"),
            listOf("launch")
        ),
        isLoading = false
    )
}
