package app.notekea.core.web.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.download.domain.InstallProgress
import app.notekea.core.download.domain.InstallSession
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.web.domain.BrowserState
import app.notekea.resources.Res
import app.notekea.resources.browser_explain
import app.notekea.resources.browser_go_on
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_BYTES = 131_970_436L
private const val PREVIEW_WIDTH_DP = 420

/**
 * Under what needed a page and had no browser to read it with: the download, its size told first, after which it goes
 * on by itself ([onGoOn]); a button to go on when a browser is there already.
 */
@Composable
fun BrowserOffer(onGoOn: () -> Unit, modifier: Modifier = Modifier) {
    val browser = LocalWebBrowser.current

    LaunchedEffect(Unit) { browser.onIntent(WebBrowserIntent.OnShown) }

    Column(modifier, Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        if (browser.state.isReady) {
            NotekeaButton(stringResource(Res.string.browser_go_on), onGoOn)
        } else {
            NotekeaMutedText(stringResource(Res.string.browser_explain))
            BrowserDownload({ browser.onIntent(WebBrowserIntent.OnDownload(onGoOn)) })
        }
    }
}

@Preview
@Composable
private fun BrowserOfferPreview() {
    val states = listOf(
        BrowserState(PREVIEW_BYTES),
        BrowserState(
            PREVIEW_BYTES,
            installation = InstallSession(Unit, InstallProgress.Downloading(PREVIEW_BYTES / 2, PREVIEW_BYTES))
        ),
        BrowserState(PREVIEW_BYTES, isDownloaded = true)
    )

    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp), Arrangement.spacedBy(NotekeaDimensions.SpacingL)) {
            states.forEach { state ->
                CompositionLocalProvider(LocalWebBrowser provides WebBrowserControls(state)) { BrowserOffer({}) }
            }
        }
    }
}
