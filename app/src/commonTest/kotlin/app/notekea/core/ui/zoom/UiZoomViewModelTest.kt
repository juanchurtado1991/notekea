package app.notekea.core.ui.zoom

import app.notekea.core.appearance.data.SettingsUiZoomStore
import app.notekea.core.appearance.domain.UiZoomStore
import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.ui.mvi.ViewModelTestBase
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class UiZoomViewModelTest : ViewModelTestBase() {
    private val store = SettingsUiZoomStore(MapSettings(), FakeAppDispatchers(testDispatcher))

    private fun viewModel(uiZoomStore: UiZoomStore = store) = UiZoomViewModel(uiZoomStore)

    @Test
    fun `the zoom starts where it was left, moves a step at a time and is kept`() = runTest(testDispatcher) {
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

        assertEquals(listOf(1.3f, 1.4f, 1.2f, 1f), listOf(kept, larger, smaller, store.scale()))
    }

    @Test
    fun `a zoom chosen before the kept one is read stays, in the window and for the next run`() =
        runTest(testDispatcher) {
            store.setScale(1.3f)
            val viewModel = viewModel()

            viewModel.onIntent(UiZoomIntent.OnLarger)
            advanceUntilIdle()

            assertEquals(listOf(1.1f, 1.1f), listOf(viewModel.state.value, store.scale()))
        }

    @Test
    fun `a zoom that cannot be read or kept still changes the window`() = runTest(testDispatcher) {
        val viewModel = viewModel(FailingStore())
        advanceUntilIdle()
        viewModel.onIntent(UiZoomIntent.OnLarger)
        advanceUntilIdle()
        assertEquals(1.1f, viewModel.state.value)
    }

    @Test
    fun `closing waits until the last zoom is kept`() = runTest(testDispatcher) {
        val kept = mutableListOf<Float>()

        val slow = object : UiZoomStore {
            override suspend fun scale(): Float = 1f

            override suspend fun setScale(scale: Float) {
                delay(if (kept.isEmpty()) 200 else 100)
                kept += scale
            }
        }

        val viewModel = viewModel(slow)
        advanceUntilIdle()

        val done = CompletableDeferred<Unit>()
        repeat(2) { viewModel.onIntent(UiZoomIntent.OnLarger) }
        viewModel.onIntent(UiZoomIntent.OnFlushRequest(done))
        done.await()

        assertEquals(listOf(1.1f, 1.2f), kept)
    }

    private class FailingStore : UiZoomStore {
        override suspend fun scale(): Float = error(MESSAGE)

        override suspend fun setScale(scale: Float) = error(MESSAGE)
    }

    private companion object {
        const val MESSAGE = "The settings file is read-only"
    }
}
