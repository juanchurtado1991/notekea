package app.notekea.core.ui.window

import androidx.compose.runtime.Composable
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.ui.shortcuts.WindowShortcut

@Composable
fun WindowCloseShortcuts(platformConventions: PlatformConventions, onClose: () -> Unit) {
    WindowShortcut(platformConventions.quitShortcut, onClose)
    WindowShortcut(platformConventions.closeWindowShortcut, onClose)
}
