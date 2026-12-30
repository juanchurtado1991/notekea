package app.notekea.core.web.presentation

sealed interface WebBrowserIntent {
    data object OnShown : WebBrowserIntent

    data class OnDownload(val onReady: () -> Unit = {}) : WebBrowserIntent

    data object OnPause : WebBrowserIntent

    data object OnCancel : WebBrowserIntent

    data object OnDelete : WebBrowserIntent
}
