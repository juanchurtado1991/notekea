package app.notekea.core.ui.shortcuts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import app.notekea.core.platform.domain.Shortcut

@Composable
fun WindowShortcut(shortcut: Shortcut, onTrigger: () -> Unit) {
    val dispatcher = LocalShortcutDispatcher.current
    val currentOnTrigger by rememberUpdatedState(onTrigger)

    DisposableEffect(dispatcher, shortcut) {
        val unregister = dispatcher.register(shortcut) { currentOnTrigger() }
        onDispose { unregister() }
    }
}
