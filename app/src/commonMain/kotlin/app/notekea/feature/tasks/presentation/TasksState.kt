package app.notekea.feature.tasks.presentation

import app.notekea.feature.tasks.domain.TaskList
import app.notekea.feature.tasks.domain.TaskView

data class TasksState(
    val view: TaskView = TaskView(),
    val list: TaskList = TaskList(),
    val isLoading: Boolean = true,
    val isWriteFailed: Boolean = false
)
