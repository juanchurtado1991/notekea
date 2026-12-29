package app.notekea.core.web.presentation

import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.web.domain.DownloadBrowserUseCase
import app.notekea.core.web.domain.FakeBrowserInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class WebBrowserViewModelTest {
    private val installer = FakeBrowserInstaller()
    private val goneOn = mutableListOf<String>()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val viewModel by lazy { WebBrowserViewModel(installer, DownloadBrowserUseCase(installer)) }

    private fun download(name: String) = viewModel.onIntent(WebBrowserIntent.OnDownload { goneOn += name })

    @Test
    fun `what waited for the browser goes on once it is there, through a pause`() {
        download("the turn")
        viewModel.onIntent(WebBrowserIntent.OnPause)
        val before = goneOn.toList()
        installer.finish()

        assertEquals(listOf(emptyList(), listOf("the turn")), listOf(before, goneOn))
        assertEquals(installer.state.value, viewModel.state.value)
    }

    @Test
    fun `a download given up or failed goes on with nothing, and a new try goes on once`() {
        download("given up")
        viewModel.onIntent(WebBrowserIntent.OnCancel)
        download("failed")
        installer.show(InstallProgress.Failed(DownloadError.Network))
        download("tried again")
        installer.finish()

        assertEquals(listOf("tried again"), goneOn)
    }

    @Test
    fun `only the last that asked for the browser goes on`() {
        download("the chat")
        download("the clip")
        installer.finish()

        assertEquals(listOf("the clip"), goneOn)
    }
}
