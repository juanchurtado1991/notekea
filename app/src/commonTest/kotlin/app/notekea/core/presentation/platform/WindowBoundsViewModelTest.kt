package app.notekea.core.presentation.platform

import app.notekea.core.appearance.data.SettingsWindowBoundsStore
import app.notekea.core.appearance.domain.WindowBounds
import app.notekea.core.appearance.domain.WindowBoundsStore
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.presentation.ViewModelTestBase
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Where the window is left is kept for the next run, and maximizing never loses its own size (audit 48). */
@OptIn(ExperimentalCoroutinesApi::class)
class WindowBoundsViewModelTest : ViewModelTestBase() {
    private val store = SettingsWindowBoundsStore(
        MapSettings(),
        FakeAppDispatchers(testDispatcher)
    )

    @Test
    fun `a window never kept has no bounds, and one moved is kept for the next run`() = runTest(
        testDispatcher
    ) {
        val firstRun = store.bounds()
        val viewModel = WindowBoundsViewModel(store)

        viewModel.onIntent(WindowBoundsIntent.OnFloating(BOUNDS))
        advanceUntilIdle()

        assertEquals(
            listOf(null, BOUNDS),
            listOf(firstRun, store.bounds())
        )
    }

    @Test
    fun `a maximized window keeps the size it goes back to`() = runTest(testDispatcher) {
        store.save(BOUNDS)
        val viewModel = WindowBoundsViewModel(store)
        advanceUntilIdle()

        viewModel.onIntent(WindowBoundsIntent.OnMaximized)
        advanceUntilIdle()

        assertEquals(
            BOUNDS.copy(isMaximized = true),
            store.bounds()
        )
    }

    @Test
    fun `a window that cannot be kept stays as it is, without an error`() = runTest(
        testDispatcher
    ) {
        val viewModel = WindowBoundsViewModel(FailingStore())
        advanceUntilIdle()
        viewModel.onIntent(WindowBoundsIntent.OnFloating(BOUNDS))
        advanceUntilIdle()
        assertEquals(BOUNDS, viewModel.state.value.bounds)
    }

    private class FailingStore : WindowBoundsStore {
        override suspend fun bounds(): WindowBounds? = error(MESSAGE)

        override suspend fun save(bounds: WindowBounds) = error(MESSAGE)
    }

    private companion object {
        const val MESSAGE = "The settings file is read-only"
        val BOUNDS = WindowBounds(
            900,
            700,
            xDp = null,
            yDp = null,
            isMaximized = false
        )
    }
}
