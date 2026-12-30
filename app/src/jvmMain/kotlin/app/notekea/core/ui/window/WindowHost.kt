package app.notekea.core.ui.window

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notekea.core.designsystem.platform.WindowCloseGuard
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.ui.shortcuts.ShortcutDispatcher

@Stable
class WindowHost(val conventions: PlatformConventions) {
    val shortcuts = ShortcutDispatcher()
    val closeGuard = WindowCloseGuard()
    val dialogs = WindowDialogs()
    var vaultName by mutableStateOf<String?>(null)
    var activeTabName by mutableStateOf<String?>(null)

    val title: String get() = WindowTitle.of(vaultName, activeTabName)
}
