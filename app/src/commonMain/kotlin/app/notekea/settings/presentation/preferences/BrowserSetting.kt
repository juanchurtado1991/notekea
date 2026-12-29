package app.notekea.settings.presentation.preferences

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaConfirmDialog
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsGroup
import app.notekea.core.presentation.designsystem.components.settings.NotekeaSettingsRow
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.web.domain.BrowserState
import app.notekea.core.web.presentation.BrowserDownload
import app.notekea.core.web.presentation.LocalWebBrowser
import app.notekea.core.web.presentation.WebBrowserControls
import app.notekea.core.web.presentation.WebBrowserIntent
import app.notekea.resources.Res
import app.notekea.resources.download_cancel
import app.notekea.resources.settings_browser
import app.notekea.resources.settings_browser_delete
import app.notekea.resources.settings_browser_delete_message
import app.notekea.resources.settings_browser_delete_title
import app.notekea.resources.settings_browser_downloaded
import app.notekea.resources.settings_browser_group
import app.notekea.resources.settings_browser_hint
import app.notekea.resources.settings_browser_none
import app.notekea.resources.settings_browser_unused
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_BYTES = 131_970_436L
private const val PREVIEW_NAME = "Google Chrome"

/**
 * Settings → General's browser: which one web pages are read with, the download of Notekea's own where there is none,
 * and its deletion.
 */
@Composable
internal fun BrowserSetting() {
    val browser = LocalWebBrowser.current
    val state = browser.state
    var isDeleting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { browser.onIntent(WebBrowserIntent.OnShown) }

    val used: @Composable () -> Unit = {
        NotekeaSettingsRow(stringResource(Res.string.settings_browser), detail = usedText(state)) {
            if (state.isDownloaded) {
                NotekeaButton(
                    stringResource(Res.string.settings_browser_delete),
                    { isDeleting = true },
                    style = NotekeaButtonStyle.SECONDARY
                )
            }
        }
    }

    val download: @Composable () -> Unit = {
        BrowserDownload(
            { browser.onIntent(WebBrowserIntent.OnDownload()) },
            Modifier.padding(NotekeaDimensions.SpacingM)
        )
    }

    NotekeaSettingsGroup(
        listOfNotNull(used, download.takeUnless { state.isReady }),
        header = stringResource(Res.string.settings_browser_group),
        footnote = stringResource(Res.string.settings_browser_hint)
    )

    if (isDeleting) {
        NotekeaConfirmDialog(
            stringResource(Res.string.settings_browser_delete_title),
            stringResource(Res.string.settings_browser_delete_message),
            stringResource(Res.string.settings_browser_delete),
            stringResource(Res.string.download_cancel),
            {
                isDeleting = false
                browser.onIntent(WebBrowserIntent.OnDelete)
            },
            { isDeleting = false },
            isDestructive = true
        )
    }
}

@Composable
private fun usedText(state: BrowserState): String = when {
    state.installedName == null && state.isDownloaded -> stringResource(Res.string.settings_browser_downloaded)
    state.installedName == null -> stringResource(Res.string.settings_browser_none)
    state.isDownloaded -> stringResource(Res.string.settings_browser_unused, state.installedName)
    else -> state.installedName
}

@Preview
@Composable
private fun BrowserSettingPreview() {
    val states = listOf(
        BrowserState(PREVIEW_BYTES, PREVIEW_NAME),
        BrowserState(PREVIEW_BYTES),
        BrowserState(PREVIEW_BYTES, isDownloaded = true)
    )

    NotekeaPreviewThemes {
        Column {
            states.forEach { state ->
                CompositionLocalProvider(LocalWebBrowser provides WebBrowserControls(state)) { BrowserSetting() }
            }
        }
    }
}
