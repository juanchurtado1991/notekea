package app.notekea.feature.settings.presentation.about.update

import app.notekea.core.common.Outcome
import app.notekea.core.platform.domain.FakeSystemEnvironment
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.settings.domain.update.CheckForUpdatesUseCase
import app.notekea.feature.settings.domain.update.FakeReleaseSource
import app.notekea.feature.settings.domain.update.PublishedVersion
import app.notekea.feature.settings.domain.update.UpdateCheck
import app.notekea.feature.settings.domain.update.UpdateError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class UpdateViewModelTest : ViewModelTestBase() {
    private val newest = PublishedVersion(1, 0, 1)

    @Test
    fun `nothing is asked until the button is pressed, and once while it is being asked`() = runTest(testDispatcher) {
        val source = FakeReleaseSource { Outcome.Success(newest) }
        val viewModel = viewModelOf(source)
        advanceUntilIdle()
        val before = source.asked

        viewModel.onIntent(UpdateIntent.OnCheck)
        runCurrent()
        val during = viewModel.state.value
        viewModel.onIntent(UpdateIntent.OnCheck)
        advanceUntilIdle()

        assertEquals(listOf(0, 1), listOf(before, source.asked))
        assertEquals(UpdateState(isChecking = true), during)
        assertEquals(UpdateState(check = UpdateCheck.Available(newest)), viewModel.state.value)
    }

    @Test
    fun `an error shows until the next try answers`() = runTest(testDispatcher) {
        val answers = ArrayDeque<Outcome<PublishedVersion?, UpdateError>>(
            listOf(Outcome.Failure(UpdateError.Offline), Outcome.Success(null))
        )

        val viewModel = viewModelOf(FakeReleaseSource { answers.removeFirst() })

        val shown = List(2) {
            viewModel.onIntent(UpdateIntent.OnCheck)
            advanceUntilIdle()
            viewModel.state.value
        }

        assertEquals(
            listOf(UpdateState(error = UpdateError.Offline), UpdateState(check = UpdateCheck.NonePublished)),
            shown
        )
    }

    @Test
    fun `an unexpected failure says GitHub gave no answer`() = runTest(testDispatcher) {
        val viewModel = viewModelOf(FakeReleaseSource { error("bug") })

        viewModel.onIntent(UpdateIntent.OnCheck)
        advanceUntilIdle()

        assertEquals(UpdateState(error = UpdateError.NoAnswer), viewModel.state.value)
    }

    private fun viewModelOf(source: FakeReleaseSource) =
        UpdateViewModel(CheckForUpdatesUseCase(source, FakeSystemEnvironment("Linux", "/home/ana")))
}
