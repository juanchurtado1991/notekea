package app.notekea.core.web.presentation

import app.notekea.core.web.domain.BrowserState

class WebBrowserControls(
    val state: BrowserState = BrowserState(downloadBytes = 0, isDownloaded = true),
    val onIntent: (WebBrowserIntent) -> Unit = {}
)
