package app.notekea.core.presentation.platform

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions

private const val PREVIEW_TEXT = "Close window and Quit are handled while this is shown"

/**
 * The system's quit and Close window shortcuts; Notekea has one window, so both go to [onClose], which lets the
 * [WindowCloseGuard] finish.
 */
@Composable
fun WindowCloseShortcuts(platformConventions: PlatformConventions, onClose: () -> Unit) {
    WindowShortcut(platformConventions.quitShortcut, onClose)
    WindowShortcut(platformConventions.closeWindowShortcut, onClose)
}

@Preview
@Composable
private fun WindowCloseShortcutsPreview() {
    NotekeaPreviewThemes {
        WindowCloseShortcuts(PreviewPlatformConventions.linux, {})
        Text(PREVIEW_TEXT)
    }
}
