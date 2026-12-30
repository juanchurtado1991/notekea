package app.notekea.feature.settings.presentation.about

import app.notekea.core.common.files.RelativePath
import app.notekea.core.logging.domain.FakeLogStore
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.logging.domain.TextClipboard
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.FakeFileOpener
import app.notekea.core.platform.domain.FakeSystemEnvironment
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.settings.domain.GetDiagnosticsUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AboutViewModelTest : ViewModelTestBase() {
    private val environment = FakeSystemEnvironment("Linux", "/home/ana")
    private val clipboard = FakeTextClipboard()
    private val fileOpener = FakeFileOpener()

    @Test
    fun `Open licenses opens the file that comes with the app`() = runTest(testDispatcher) {
        val viewModel = viewModel()

        viewModel.onIntent(AboutIntent.OnOpenLicenses)
        advanceUntilIdle()

        assertEquals(listOf(RelativePath("licenses/LICENSES.txt")), fileOpener.opened)
        assertEquals(AboutState(), viewModel.state.value)
    }

    @Test
    fun `Open licenses says so when it cannot, until it can`() = runTest(testDispatcher) {
        val viewModel = viewModel()

        fileOpener.failure = NotesError.OpenFailed("licenses/LICENSES.txt")
        viewModel.onIntent(AboutIntent.OnOpenLicenses)
        advanceUntilIdle()
        assertEquals(AboutState(hasLicensesFailed = true), viewModel.state.value)

        fileOpener.failure = null
        viewModel.onIntent(AboutIntent.OnOpenLicenses)
        advanceUntilIdle()
        assertEquals(AboutState(), viewModel.state.value)
    }

    @Test
    fun `Copy diagnostics says so when they cannot be copied`() = runTest(testDispatcher) {
        val viewModel = viewModel(
            clipboard = object : TextClipboard {
                override fun copy(text: String): Unit = error("bug")
            }
        )

        viewModel.onIntent(AboutIntent.OnCopyDiagnostics)
        advanceUntilIdle()

        assertEquals(AboutState(hasCopyFailed = true), viewModel.state.value)
    }

    @Test
    fun `Copy diagnostics puts them on the clipboard and says it did`() = runTest(testDispatcher) {
        val viewModel = viewModel(FakeLogStore(listOf("I VaultTreeViewModel: Vault tree loaded: 30 notes")))

        viewModel.onIntent(AboutIntent.OnCopyDiagnostics)
        advanceUntilIdle()

        assertEquals(true, viewModel.state.value.isDiagnosticsCopied)

        assertEquals(
            "Notekea diagnostics",
            clipboard.copied
                .single()
                .lines()
                .first()
        )

        assertEquals(
            "I VaultTreeViewModel: Vault tree loaded: 30 notes",
            clipboard.copied
                .single()
                .trimEnd()
                .lines()
                .last()
        )
    }

    private fun viewModel(
        log: FakeLogStore = FakeLogStore(emptyList()),
        clipboard: TextClipboard = this.clipboard
    ) = AboutViewModel(GetDiagnosticsUseCase(environment, log), clipboard, environment, fileOpener)
}
