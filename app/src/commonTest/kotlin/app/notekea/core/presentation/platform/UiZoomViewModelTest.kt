package app.notekea.core.presentation.platform

import app.notekea.core.appearance.data.SettingsUiZoomStore
import app.notekea.core.appearance.domain.UiZoomStore
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.presentation.ViewModelTestBase
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The window's zoom lives in a view model: it comes back, is kept, and a failing store breaks nothing (audit 60). */
@OptIn(ExperimentalCoroutinesApi::class)
class UiZoomViewModelTest : ViewModelTestBase() {
    private val store = SettingsUiZoomStore(
        MapSettings(),
        FakeAppDispatchers(testDispatcher)
    )

    private fun viewModel(
        uiZoomStore: UiZoomStore = store
    ) = UiZoomViewModel(uiZoomStore)

    @Test
    fun `the zoom starts where it was left, moves a step at a time and is kept`() = runTest(
        testDispatcher
    ) {
        store.setScale(1.3f)
        val viewModel = viewModel()
        advanceUntilIdle()
        val kept = viewModel.state.value

        viewModel.onIntent(UiZoomIntent.OnLarger)
        advanceUntilIdle()
        val larger = store.scale()
        viewModel.onIntent(UiZoomIntent.OnSmaller)
        viewModel.onIntent(UiZoomIntent.OnSmaller)
        advanceUntilIdle()
        val smaller = store.scale()
        viewModel.onIntent(UiZoomIntent.OnReset)
        advanceUntilIdle()

        assertEquals(
            listOf(1.3f, 1.4f, 1.2f, 1f),
            listOf(kept, larger, smaller, store.scale())
        )
    }

    // The code review of 2026-11-22: the kept zoom, read late, was put over the one just chosen.
    @Test
    fun `a zoom chosen before the kept one is read stays, in the window and for the next run`() =
        runTest(testDispatcher) {
            store.setScale(1.3f)
            val viewModel = viewModel()

            viewModel.onIntent(UiZoomIntent.OnLarger)
            advanceUntilIdle()

            assertEquals(
                listOf(1.1f, 1.1f),
                listOf(viewModel.state.value, store.scale())
            )
        }

    @Test
    fun `a zoom that cannot be read or kept still changes the window`() = runTest(
        testDispatcher
    ) {
        val viewModel = viewModel(FailingStore())
        advanceUntilIdle()
        viewModel.onIntent(UiZoomIntent.OnLarger)
        advanceUntilIdle()
        assertEquals(1.1f, viewModel.state.value)
    }

    private class FailingStore : UiZoomStore {
        override suspend fun scale(): Float = error(MESSAGE)

        override suspend fun setScale(scale: Float) = error(MESSAGE)
    }

    private companion object {
        const val MESSAGE = "The settings file is read-only"
    }
}
