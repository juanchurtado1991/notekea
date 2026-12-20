package app.notekea.tasks.presentation

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.presentation.BaseViewModel
import app.notekea.tasks.domain.ListTasksUseCase
import app.notekea.tasks.domain.SetTaskDoneUseCase
import app.notekea.tasks.domain.TaskRow
import app.notekea.tasks.domain.TaskView
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The Tasks tab for the vault at [vaultPath]: every change lists the tasks again off the UI thread, and so does the
 * next local midnight while the tab shows; nothing runs while it is closed. A checked task shows at once.
 */
class TasksViewModel(
    private val vaultPath: String,
    private val listTasks: ListTasksUseCase,
    private val setTaskDone: SetTaskDoneUseCase,
    private val clock: Clock,
    private val localCalendar: LocalCalendar,
    private val dispatchers: AppDispatchers
) : BaseViewModel<TasksState, TasksIntent, TasksEffect>(initialState = TasksState()) {
    private val writes = Mutex()
    private var notes: Collection<NoteEntry> = emptyList()
    private var isShown = false
    private var refreshJob: Job? = null
    private var midnightJob: Job? = null

    override fun handleIntent(intent: TasksIntent) {
        when (intent) {
            is TasksIntent.OnNotesChange -> {
                notes = intent.notes
                refresh()
            }

            is TasksIntent.OnShownChange -> {
                isShown = intent.isShown
                refresh()
            }

            is TasksIntent.OnGroupingChange -> {
                change { it.copy(grouping = intent.grouping) }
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
                toggle(row = intent.row)
            }

            is TasksIntent.OnTaskOpen -> {
                emit(effect = openEffectOf(row = intent.row))
            }

            TasksIntent.OnNoticeDismiss -> {
                reduce { it.copy(isWriteFailed = false) }
            }
        }
    }

    private fun openEffectOf(row: TaskRow): TasksEffect {
        val textStart = minOf(
            a = row.task.stateIndex + BOX_END,
            b = row.task.endIndex
        )

        return TasksEffect.OpenNote(
            path = row.path,
            range = textStart until row.task.endIndex
        )
    }

    private fun change(update: (TaskView) -> TaskView) {
        reduce { it.copy(view = update(it.view)) }
        refresh()
    }

    private fun refresh() {
        if (!isShown) {
            midnightJob?.cancel()
            return
        }

        val view = state.value.view
        val shown = notes
        val now = clock.now()
        val today = localCalendar.momentOf(instant = now).date
        refreshJob?.cancel()

        followMidnight(now = now)

        refreshJob = launchLogged(message = UNEXPECTED_ERROR) {
            val list = withContext(context = dispatchers.default) { listTasks(view, shown, today) }
            reduce { it.copy(list = list, isLoading = false) }
        }
    }

    /**
     * Lists the tasks again at the next local midnight after [now], where the user is, so "today" does not
     * go stale while the tab stays open overnight (bug hunt K7). A clock that has not moved since (a fixed one) lists
     * none.
     */
    private fun followMidnight(now: Instant) {
        midnightJob?.cancel()

        midnightJob = launchLogged(message = UNEXPECTED_ERROR) {
            delay(duration = localCalendar.momentOf(instant = now).untilNextMidnight)
            if (clock.now() > now) refresh()
        }
    }

    private fun toggle(row: TaskRow) {
        launchGuarded(onError = ::showFailure) {
            // In turn: a second click on the same note must read what the first one wrote.
            val rewrite = writes.withLock { setTaskDone(vaultPath = vaultPath, row = row) }

            if (rewrite == null) {
                reduce { it.copy(isWriteFailed = true) }
            } else {
                emit(
                    effect = TasksEffect.NoteRewritten(path = row.path, original = rewrite.original)
                )

                notes = notes.map {
                    if (it.file.path == row.path) {
                        toggled(entry = it, row = row)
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
        logger.e(throwable = throwable) { UNEXPECTED_ERROR }
        reduce { it.copy(isWriteFailed = true) }
    }

    private companion object {
        const val BOX_END = 3
        const val UNEXPECTED_ERROR = "Unexpected tasks failure"
    }
}
