package app.notekea.settings.presentation.about

import app.notekea.core.logging.domain.FakeLogStore
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.logging.domain.TextClipboard
import app.notekea.core.platform.domain.FakeSystemEnvironment
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.settings.domain.GetDiagnosticsUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class AboutViewModelTest : ViewModelTestBase() {
    private val clipboard = FakeTextClipboard()

    @Test
    fun `Copy diagnostics says so when they cannot be copied`() = runTest(testDispatcher) {
        val viewModel = AboutViewModel(
            GetDiagnosticsUseCase(
                FakeSystemEnvironment(
                    "Linux",
                    "/home/ana"
                ),
                FakeLogStore(emptyList())
            ),
            object : TextClipboard {
                override fun copy(text: String): Unit = error("bug")
            }
        )

        viewModel.onIntent(AboutIntent.OnCopyDiagnostics)
        advanceUntilIdle()

        assertEquals(AboutState(hasCopyFailed = true), viewModel.state.value)
    }

    @Test
    fun `Copy diagnostics puts them on the clipboard and says it did`() = runTest(testDispatcher) {
        val viewModel = AboutViewModel(
            GetDiagnosticsUseCase(
                FakeSystemEnvironment(
                    "Linux",
                    "/home/ana"
                ),
                FakeLogStore(
                    listOf("I VaultTreeViewModel: Vault tree loaded: 30 notes")
                )
            ),
            clipboard
        )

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
}
