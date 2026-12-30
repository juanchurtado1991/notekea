package app.notekea.feature.tasks.domain

import app.notekea.core.common.files.RelativePath

sealed interface TaskGroup {
    val rows: List<TaskRow>

    /** done and total count all the note's tasks, whether or not the done ones are among rows. */
    data class OfNote(
        val path: RelativePath,
        override val rows: List<TaskRow>,
        val done: Int,
        val total: Int
    ) : TaskGroup

    data class OfDate(val date: TaskWhen, override val rows: List<TaskRow>) : TaskGroup
}
