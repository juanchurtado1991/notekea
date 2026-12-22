package app.notekea.tasks.presentation

import androidx.lifecycle.viewModelScope
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.domain.time.days
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.tasks.domain.ListTasksUseCase
import app.notekea.tasks.domain.SetTaskDoneUseCase
import app.notekea.tasks.domain.TaskGroup
import app.notekea.tasks.domain.TaskGrouping
import app.notekea.tasks.domain.TaskRow
import app.notekea.tasks.domain.TaskWhen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModelTest : ViewModelTestBase() {
    private val store = FakeNoteContentStore()
    private val viewModel by lazy {
        TasksViewModel(
            VAULT,
            ListTasksUseCase(),
            SetTaskDoneUseCase(
                store,
                ApplyLinkUpdatesUseCase(store)
            ),
            flowOf(TODAY),
            FakeAppDispatchers(testDispatcher)
        )
    }

    @AfterTest
    fun tearDown() {
        viewModel.viewModelScope.cancel()
    }

    private fun TestScope.show() {
        viewModel.onIntent(TasksIntent.OnNotesChange(listOf(NOTE)))
        viewModel.onIntent(TasksIntent.OnShownChange(true))
        advanceUntilIdle()
    }

    private fun rows(): List<TaskRow> = viewModel.state.value.list.groups
        .flatMap { it.rows }

    @Test
    fun `nothing runs until the tab shows`() = runTest(testDispatcher) {
        viewModel.onIntent(TasksIntent.OnNotesChange(listOf(NOTE)))
        advanceUntilIdle()
        val before = viewModel.state.value.isLoading

        show()

        assertTrue(before)

        assertEquals(
            listOf("Write", "Ship"),
            rows().map { it.task.text }
        )
    }

    @Test
    fun `grouping by date uses today`() = runTest(testDispatcher) {
        show()
        viewModel.onIntent(TasksIntent.OnGroupingChange(TaskGrouping.DATE))
        advanceUntilIdle()

        val first = viewModel.state.value.list.groups
            .first()

        assertEquals(
            TaskWhen.OVERDUE,
            (first as TaskGroup.OfDate).date
        )
    }

    // Bug hunt K7: "today" was only worked out on a change, so it went stale while the tab stayed open overnight.
    @Test
    fun `the tasks are listed again at local midnight while the tab shows`() = runTest(testDispatcher) {
        val start = TODAY.plusDays(-1).epochDay * SECONDS_IN_DAY + LATE_EVENING

        val tickingClock = object : Clock {
            override fun now(): Instant = Instant.fromEpochSeconds(
                start + testDispatcher.scheduler.currentTime / 1_000
            )
        }

        val overnight = TasksViewModel(
            VAULT,
            ListTasksUseCase(),
            SetTaskDoneUseCase(
                store,
                ApplyLinkUpdatesUseCase(store)
            ),
            days(tickingClock, FakeLocalCalendar()),
            FakeAppDispatchers(testDispatcher)
        )

        overnight.onIntent(TasksIntent.OnNotesChange(listOf(NOTE)))
        overnight.onIntent(TasksIntent.OnShownChange(true))
        overnight.onIntent(TasksIntent.OnGroupingChange(TaskGrouping.DATE))
        runCurrent()
        val evening = firstGroupOf(overnight)
        advanceTimeBy(2 * 60 * 60 * 1_000L)
        runCurrent()

        assertEquals(
            TaskWhen.TODAY to TaskWhen.OVERDUE,
            evening to firstGroupOf(overnight)
        )

        overnight.viewModelScope.cancel()
    }

    @Test
    fun `checking a task writes that one character, tells the editors and leaves the list at once`() =
        runTest(testDispatcher) {
            store.texts[PATH] = TEXT
            show()
            viewModel.onIntent(TasksIntent.OnTaskToggle(rows().first()))
            val effect = viewModel.effects.first()
            advanceUntilIdle()

            assertEquals(
                "- [x] Write\n- [ ] Ship\n",
                store.texts[PATH]
            )

            assertEquals(
                TasksEffect.NoteRewritten(PATH, TEXT),
                effect
            )

            assertEquals(
                listOf("Ship"),
                rows().map { it.task.text }
            )
        }

    @Test
    fun `a second click before the list changes neither undoes the first nor fails`() = runTest(testDispatcher) {
        store.texts[PATH] = TEXT
        show()
        val row = rows().first()

        repeat(2) { viewModel.onIntent(TasksIntent.OnTaskToggle(row)) }

        advanceUntilIdle()

        assertEquals(
            "- [x] Write\n- [ ] Ship\n",
            store.texts[PATH]
        )

        assertEquals(false, viewModel.state.value.isWriteFailed)
    }

    @Test
    fun `another task now at the same place is left alone`() = runTest(testDispatcher) {
        store.texts[PATH] = "- [ ] Something much longer\n- [ ] Ship\n"
        show()
        viewModel.onIntent(TasksIntent.OnTaskToggle(rows().first()))
        advanceUntilIdle()

        assertEquals(
            "- [ ] Something much longer\n- [ ] Ship\n",
            store.texts[PATH]
        )

        assertTrue(viewModel.state.value.isWriteFailed)
    }

    @Test
    fun `a note whose task moved is left alone, and says so`() = runTest(testDispatcher) {
        store.texts[PATH] = "New first line\n$TEXT"
        show()
        viewModel.onIntent(TasksIntent.OnTaskToggle(rows().first()))
        advanceUntilIdle()

        assertEquals(
            "New first line\n$TEXT",
            store.texts[PATH]
        )

        assertTrue(viewModel.state.value.isWriteFailed)
    }

    @Test
    fun `opening a task selects it in its note`() = runTest(testDispatcher) {
        show()
        viewModel.onIntent(TasksIntent.OnTaskOpen(rows().first()))

        val effect = assertIs<TasksEffect.OpenNote>(viewModel.effects.first())

        assertEquals(
            6 until 11,
            effect.range
        )
    }

    private fun firstGroupOf(model: TasksViewModel): TaskWhen {
        val first = model.state.value.list.groups
            .first()
        return (first as TaskGroup.OfDate).date
    }

    private companion object {
        const val TEXT = "- [ ] Write\n- [ ] Ship\n"
        const val VAULT = "/vault"
        const val SECONDS_IN_DAY = 86_400L
        const val LATE_EVENING = 23 * 60 * 60L
        val PATH = RelativePath("Plan.md")
        val TODAY = CalendarDate(2026, 11, 6)
        val NOTE = NoteEntry(
            NoteFile(PATH, null, null),
            NoteMetadata.NONE.copy(
                tasks = listOf(
                    NoteTask(
                        3,
                        11,
                        "Write",
                        false,
                        date = TODAY.plusDays(-1)
                    ),
                    NoteTask(15, 22, "Ship", false)
                )
            )
        )
    }
}
