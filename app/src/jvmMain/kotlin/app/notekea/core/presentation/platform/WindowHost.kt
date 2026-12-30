package app.notekea.core.presentation.platform

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notekea.core.platform.domain.PlatformConventions

@Stable
class WindowHost(val conventions: PlatformConventions) {
    val shortcuts = ShortcutDispatcher()
    val closeGuard = WindowCloseGuard()
    val dialogs = WindowDialogs()
    var vaultName by mutableStateOf<String?>(null)
    var activeTabName by mutableStateOf<String?>(null)

    val title: String get() = WindowTitle.of(vaultName, activeTabName)
}
