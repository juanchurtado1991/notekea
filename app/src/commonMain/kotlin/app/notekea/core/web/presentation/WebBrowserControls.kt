package app.notekea.core.web.presentation

import app.notekea.core.web.domain.BrowserState

/** The window's browser for web pages, for any screen in it; one that was given none takes pages as readable. */
class WebBrowserControls(
    val state: BrowserState = BrowserState(downloadBytes = 0, isDownloaded = true),
    val onIntent: (WebBrowserIntent) -> Unit = {}
)
