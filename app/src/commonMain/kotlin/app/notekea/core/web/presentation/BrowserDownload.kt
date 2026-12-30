package app.notekea.core.web.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.download.presentation.InstallationView
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.formatBytes
import app.notekea.core.presentation.platform.textString
import app.notekea.resources.Res
import app.notekea.resources.browser_download
import app.notekea.resources.browser_progress_label
import app.notekea.resources.browser_to_install

/**
 * The browser's download: its button with the size, or how far it is once [onDownload] started it; where the system
 * would not run it, what to install instead.
 */
@Composable
fun BrowserDownload(onDownload: () -> Unit, modifier: Modifier = Modifier) {
    val browser = LocalWebBrowser.current
    val installation = browser.state.installation

    if (!browser.state.isDownloadable) return NotekeaMutedText(textString(Res.string.browser_to_install), modifier)

    if (installation == null) {
        NotekeaButton(
            textString(Res.string.browser_download, formatBytes(browser.state.downloadBytes)),
            onDownload,
            modifier
        )
    } else {
        InstallationView(
            installation.progress,
            installation.isPaused,
            textString(Res.string.browser_progress_label),
            onDownload,
            { browser.onIntent(WebBrowserIntent.OnPause) },
            { browser.onIntent(WebBrowserIntent.OnCancel) },
            modifier
        )
    }
}
