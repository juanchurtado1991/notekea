package app.notekea.ai.presentation

import app.notekea.ai.domain.FakeModelInstaller
import app.notekea.ai.domain.InstallProgress
import app.notekea.ai.domain.InstallSession
import app.notekea.ai.domain.ModelSize
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.presentation.effectsOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The model's installation in the status bar: its progress as it goes, and a click that opens Settings. */
@OptIn(ExperimentalCoroutinesApi::class)
class ModelDownloadViewModelTest : ViewModelTestBase() {
    private val installer = FakeModelInstaller()

    @Test
    fun `the installation's progress follows the installer, and a click opens Settings`() = runTest(
        testDispatcher
    ) {
        val viewModel = ModelDownloadViewModel(installer)
        val effects = effectsOf(viewModel)

        advanceUntilIdle()
        val idle = viewModel.state.value.fraction

        installer.current.value = InstallSession(
            ModelSize.STANDARD,
            InstallProgress.Downloading(250, 1_000)
        )

        advanceUntilIdle()
        val downloading = viewModel.state.value.fraction

        installer.current.value = null
        viewModel.onIntent(ModelDownloadIntent.OnOpen)
        advanceUntilIdle()
        // The effect's collector runs in the background, which advanceUntilIdle leaves alone.
        runCurrent()

        assertEquals(
            listOf(null, 0.25f, null) to listOf<ModelDownloadEffect>(
                ModelDownloadEffect.OpenSettings
            ),
            listOf(idle, downloading, viewModel.state.value.session) to effects.toList()
        )
    }
}
