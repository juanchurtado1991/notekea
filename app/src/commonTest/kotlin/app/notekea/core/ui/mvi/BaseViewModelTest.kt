package app.notekea.core.ui.mvi

import app.cash.turbine.test
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class BaseViewModelTest : ViewModelTestBase() {
    @Test
    fun `cancellation is not reported as an error`() = runTest(testDispatcher) {
        val viewModel = CounterViewModel()
        viewModel.onIntent(CounterIntent.Cancel)
        advanceUntilIdle()
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun `effects are delivered once even when emitted before collection`() = runTest(testDispatcher) {
        val viewModel = CounterViewModel()

        viewModel.onIntent(CounterIntent.Notify)

        viewModel.effects.test {
            assertEquals(CounterEffect.Notified, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `initial state is exposed before any intent`() {
        val viewModel = CounterViewModel()
        assertEquals(CounterState(INITIAL_COUNT), viewModel.state.value)
    }

    @Test
    fun `reduce updates the state`() {
        val viewModel = CounterViewModel()

        viewModel.onIntent(CounterIntent.Increment)
        viewModel.onIntent(CounterIntent.Increment)

        assertEquals(INITIAL_COUNT + 2, viewModel.state.value.count)
    }

    @Test
    fun `unexpected exceptions in guarded work are routed to onError`() = runTest(testDispatcher) {
        val viewModel = CounterViewModel()
        viewModel.onIntent(CounterIntent.Fail)
        advanceUntilIdle()
        assertEquals(FAILURE_MESSAGE, viewModel.state.value.error)
    }

    @Test
    fun `an item that fails is told and the ones after it are still handled`() = runTest {
        val handled = mutableListOf<Int>()
        val told = mutableListOf<String?>()

        flowOf(1, 2, 3).collectGuarded({ told += it.message }) {
            if (it == 2) error(FAILURE_MESSAGE)
            handled += it
        }

        assertEquals(listOf(1, 3) to listOf<String?>(FAILURE_MESSAGE), handled to told)
    }

    private data class CounterState(val count: Int = INITIAL_COUNT, val error: String? = null)

    private sealed interface CounterIntent {
        data object Cancel : CounterIntent

        data object Fail : CounterIntent

        data object Increment : CounterIntent

        data object Notify : CounterIntent
    }

    private sealed interface CounterEffect {
        data object Notified : CounterEffect
    }

    private class CounterViewModel : BaseViewModel<CounterState, CounterIntent, CounterEffect>(CounterState()) {
        override fun handleIntent(intent: CounterIntent) {
            when (intent) {
                CounterIntent.Cancel -> {
                    launchGuarded(::showError) {
                        throw CancellationException(FAILURE_MESSAGE)
                    }
                }

                CounterIntent.Fail -> {
                    launchGuarded(::showError) { error(FAILURE_MESSAGE) }
                }

                CounterIntent.Increment -> {
                    reduce { it.copy(it.count + 1) }
                }

                CounterIntent.Notify -> {
                    emit(CounterEffect.Notified)
                }
            }
        }

        private fun showError(throwable: Throwable) {
            reduce { it.copy(error = throwable.message) }
        }
    }

    companion object {
        private const val FAILURE_MESSAGE = "boom"
        private const val INITIAL_COUNT = 0
    }
}
