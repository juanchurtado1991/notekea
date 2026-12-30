package app.notekea.core.web.presentation

import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.web.domain.BrowserInstaller
import app.notekea.core.web.domain.BrowserState
import app.notekea.core.web.domain.DownloadBrowserUseCase
import kotlinx.coroutines.Job

class WebBrowserViewModel(
    private val installer: BrowserInstaller,
    private val downloadBrowser: DownloadBrowserUseCase
) : BaseViewModel<BrowserState, WebBrowserIntent, Nothing>(installer.state.value) {
    private var waiting: Job? = null

    init {
        launchLogged(FAILED_MESSAGE) {
            installer.state.collect { state -> reduce { state } }
        }
    }

    override fun handleIntent(intent: WebBrowserIntent) = when (intent) {
        WebBrowserIntent.OnShown -> installer.check()
        is WebBrowserIntent.OnDownload -> download(intent.onReady)
        WebBrowserIntent.OnPause -> installer.pause()
        WebBrowserIntent.OnCancel -> installer.cancel()
        WebBrowserIntent.OnDelete -> installer.delete()
    }

    private fun download(goOn: () -> Unit) {
        waiting?.cancel()

        waiting = launchLogged(FAILED_MESSAGE) {
            if (downloadBrowser()) goOn()
        }
    }

    private companion object {
        const val FAILED_MESSAGE = "The browser for web pages could not be followed"
    }
}
