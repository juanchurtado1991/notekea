package app.notekea.feature.settings.presentation.about

import app.notekea.core.logging.domain.FakeLogStore
import app.notekea.core.logging.domain.FakeTextClipboard
import app.notekea.core.logging.domain.TextClipboard
import app.notekea.core.platform.domain.FakeSystemEnvironment
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.settings.domain.GetDiagnosticsUseCase
import app.notekea.feature.settings.domain.GetSystemDetailsUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class AboutViewModelTest : ViewModelTestBase() {
    private val clipboard = FakeTextClipboard()
    private val details = GetSystemDetailsUseCase(FakeSystemEnvironment("Linux", "/home/ana"))

    @Test
    fun `a problem reported takes the version and the system, never the log nor a folder`() = runTest(testDispatcher) {
        val viewModel = AboutViewModel(
            GetDiagnosticsUseCase(details, FakeLogStore(listOf("a line of the log"))),
            details,
            clipboard
        )

        viewModel.onIntent(AboutIntent.OnReportProblem)
        advanceUntilIdle()

        val copied = clipboard.copied.single()

        assertEquals(AboutState(isReportCopied = true), viewModel.state.value)

        assertEquals(
            listOf("Version", "OS", "Java"),
            copied.lines().map { it.substringBefore(":") }
        )

        assertEquals(false, "/home/ana" in copied)
    }

    @Test
    fun `Copy diagnostics says so when they cannot be copied`() = runTest(testDispatcher) {
        val viewModel = AboutViewModel(
            GetDiagnosticsUseCase(details, FakeLogStore(emptyList())),
            details,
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
                details,
                FakeLogStore(listOf("I VaultTreeViewModel: Vault tree loaded: 30 notes"))
            ),
            details,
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
