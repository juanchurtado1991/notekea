package app.notekea.tasks.presentation

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.presentation.BaseViewModel
import app.notekea.tasks.domain.ListTasksUseCase
import app.notekea.tasks.domain.SetTaskDoneUseCase
import app.notekea.tasks.domain.TaskRow
import app.notekea.tasks.domain.TaskView
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The Tasks tab for the vault at [vaultPath]: every change lists the tasks again off the UI thread, and so does the
 * next local midnight while the tab shows; nothing runs while it is closed. A checked task shows at once.
 */
class TasksViewModel(
    private val vaultPath: String,
    private val listTasks: ListTasksUseCase,
    private val setTaskDone: SetTaskDoneUseCase,
    private val days: Flow<CalendarDate>,
    private val dispatchers: AppDispatchers
) : BaseViewModel<TasksState, TasksIntent, TasksEffect>(TasksState()) {
    private val writes = Mutex()
    private var notes: Collection<NoteEntry> = emptyList()
    private var isShown = false
    private var refreshJob: Job? = null
    private var dayJob: Job? = null

    override fun handleIntent(intent: TasksIntent) {
        when (intent) {
            is TasksIntent.OnNotesChange -> {
                notes = intent.notes
                refresh()
            }

            is TasksIntent.OnShownChange -> {
                shownChanged(intent.isShown)
            }

            is TasksIntent.OnGroupingChange -> {
                change { it.copy(intent.grouping) }
            }

            is TasksIntent.OnFolderChange -> {
                change { it.copy(folder = intent.folder) }
            }

            is TasksIntent.OnTagChange -> {
                change { it.copy(tag = intent.tag) }
            }

            TasksIntent.OnShowDoneToggle -> {
                change { it.copy(showsDone = !it.showsDone) }
            }

            is TasksIntent.OnTaskToggle -> {
                toggle(intent.row)
            }

            is TasksIntent.OnTaskOpen -> {
                emit(openEffectOf(intent.row))
            }

            TasksIntent.OnNoticeDismiss -> {
                reduce { it.copy(isWriteFailed = false) }
            }
        }
    }

    private fun openEffectOf(row: TaskRow): TasksEffect {
        return TasksEffect.OpenNote(
            row.path,
            row.task.textStart until row.task.endIndex
        )
    }

    private fun change(update: (TaskView) -> TaskView) {
        reduce { it.copy(update(it.view)) }
        refresh()
    }

    // Listed when the tab shows, and again each day it stays open, so "today" does not go stale overnight.
    private fun shownChanged(isNowShown: Boolean) {
        isShown = isNowShown
        dayJob?.cancel()
        if (isShown) dayJob = launchLogged(UNEXPECTED_ERROR) { days.collect { refresh() } }
    }

    private fun refresh() {
        if (!isShown) return

        val view = state.value.view
        val shown = notes
        refreshJob?.cancel()

        refreshJob = launchLogged(UNEXPECTED_ERROR) {
            val today = days.first()
            val list = withContext(dispatchers.default) { listTasks(view, shown, today) }
            reduce { it.copy(list = list, isLoading = false) }
        }
    }

    private fun toggle(row: TaskRow) {
        launchGuarded(::showFailure) {
            // In turn: a second click on the same note must read what the first one wrote.
            val rewrite = writes.withLock { setTaskDone(vaultPath, row) }

            if (rewrite == null) {
                reduce { it.copy(isWriteFailed = true) }
            } else {
                emit(
                    TasksEffect.NoteRewritten(row.path, rewrite.original)
                )

                notes = notes.map {
                    if (it.file.path == row.path) {
                        toggled(it, row)
                    } else {
                        it
                    }
                }

                refresh()
            }
        }
    }

    private fun toggled(entry: NoteEntry, row: TaskRow): NoteEntry {
        val tasks = entry.metadata.tasks.map { task ->
            if (task.stateIndex == row.task.stateIndex) {
                task.copy(isDone = !row.task.isDone)
            } else {
                task
            }
        }

        return entry.copy(metadata = entry.metadata.copy(tasks = tasks))
    }

    private fun showFailure(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR }
        reduce { it.copy(isWriteFailed = true) }
    }

    private companion object {
        const val UNEXPECTED_ERROR = "Unexpected tasks failure"
    }
}
