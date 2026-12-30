package app.notekea.feature.tasks.domain

data class TaskList(
    val groups: List<TaskGroup> = emptyList(),
    val open: Int = 0,
    val total: Int = 0,
    val folders: List<String> = emptyList(),
    val tags: List<String> = emptyList()
)
