package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import app.notekea.core.platform.domain.PlatformConventions

/**
 * The system's quit and Close window shortcuts; Notekea has one window, so both go to [onClose], which lets the
 * [WindowCloseGuard] finish.
 */
@Composable
fun WindowCloseShortcuts(platformConventions: PlatformConventions, onClose: () -> Unit) {
    WindowShortcut(platformConventions.quitShortcut, onClose)
    WindowShortcut(platformConventions.closeWindowShortcut, onClose)
}
