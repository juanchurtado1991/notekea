package app.notekea.core.web.presentation

sealed interface WebBrowserIntent {
    /** Something that needs a browser is shown: one may have been installed or removed meanwhile. */
    data object OnShown : WebBrowserIntent

    /** Download, Resume or Try again; [onReady] is what waited for the browser, done once it is there. */
    data class OnDownload(val onReady: () -> Unit = {}) : WebBrowserIntent

    data object OnPause : WebBrowserIntent

    data object OnCancel : WebBrowserIntent

    data object OnDelete : WebBrowserIntent
}
