package app.notekea.feature.tasks.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask

data class TaskRow(
    val path: RelativePath,
    val task: NoteTask,
    val due: TaskWhen
)
