package app.notekea.tasks.presentation

import app.notekea.tasks.domain.TaskList
import app.notekea.tasks.domain.TaskView

data class TasksState(
    val view: TaskView = TaskView(),
    val list: TaskList = TaskList(),
    val isLoading: Boolean = true,
    val isWriteFailed: Boolean = false
)
