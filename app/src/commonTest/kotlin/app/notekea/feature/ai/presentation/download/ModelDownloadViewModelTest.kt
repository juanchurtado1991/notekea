package app.notekea.feature.ai.presentation.download

import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.core.ui.mvi.effectsOf
import app.notekea.feature.ai.domain.FakeModelInstaller
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ModelDownloadViewModelTest : ViewModelTestBase() {
    private val installer = FakeModelInstaller()

    @Test
    fun `the installation's progress follows the installer, and a click opens Settings`() = runTest(testDispatcher) {
        val viewModel = ModelDownloadViewModel(installer)
        val effects = effectsOf(viewModel)

        advanceUntilIdle()
        val idle = viewModel.state.value.fraction

        installer.current.value = InstallSession(ModelSize.STANDARD, InstallProgress.Downloading(250, 1_000))

        advanceUntilIdle()
        val downloading = viewModel.state.value.fraction

        installer.current.value = null
        viewModel.onIntent(ModelDownloadIntent.OnOpen)
        advanceUntilIdle()
        // The effect's collector runs in the background, which advanceUntilIdle leaves alone.
        runCurrent()

        assertEquals(
            listOf(null, 0.25f, null) to listOf<ModelDownloadEffect>(ModelDownloadEffect.OpenSettings),
            listOf(idle, downloading, viewModel.state.value.session) to effects.toList()
        )
    }
}
