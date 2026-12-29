package app.notekea.core.web.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.download.presentation.InstallationView
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.formatBytes
import app.notekea.core.presentation.platform.textString
import app.notekea.core.web.domain.BrowserState
import app.notekea.resources.Res
import app.notekea.resources.browser_download
import app.notekea.resources.browser_progress_label
import app.notekea.resources.browser_to_install

private const val PREVIEW_BYTES = 131_970_436L
private const val PREVIEW_WIDTH_DP = 420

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

@Preview
@Composable
private fun BrowserDownloadPreview() {
    val states = listOf(BrowserState(PREVIEW_BYTES), BrowserState(PREVIEW_BYTES, isDownloadable = false))

    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp), Arrangement.spacedBy(NotekeaDimensions.SpacingL)) {
            states.forEach { state ->
                CompositionLocalProvider(LocalWebBrowser provides WebBrowserControls(state)) { BrowserDownload({}) }
            }
        }
    }
}
