package app.notekea.core.web.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.textString
import app.notekea.resources.Res
import app.notekea.resources.browser_explain
import app.notekea.resources.browser_go_on

/**
 * Under what needed a page and had no browser to read it with: the download, its size told first, after which it goes
 * on by itself ([onGoOn]); a button to go on when a browser is there already, or is the person's to install.
 */
@Composable
fun BrowserOffer(onGoOn: () -> Unit, modifier: Modifier = Modifier) {
    val browser = LocalWebBrowser.current

    LaunchedEffect(Unit) { browser.onIntent(WebBrowserIntent.OnShown) }

    Column(modifier, Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        val isToDownload = !browser.state.isReady && browser.state.isDownloadable
        if (isToDownload) NotekeaMutedText(textString(Res.string.browser_explain))

        if (!browser.state.isReady) {
            BrowserDownload({ browser.onIntent(WebBrowserIntent.OnDownload(onGoOn)) })
        }

        if (!isToDownload) NotekeaButton(textString(Res.string.browser_go_on), onGoOn)
    }
}
