package app.notekea.feature.tasks.domain

data class TaskView(
    val grouping: TaskGrouping = TaskGrouping.NOTE,
    val folder: String? = null,
    val tag: String? = null,
    val showsDone: Boolean = false
)
