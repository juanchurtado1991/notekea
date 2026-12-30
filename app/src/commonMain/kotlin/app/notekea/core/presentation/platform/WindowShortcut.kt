package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import app.notekea.core.platform.domain.Shortcut

/**
 * Registers [shortcut] with the window's [ShortcutDispatcher] while in the composition; the latest [onTrigger] always
 * runs.
 */
@Composable
fun WindowShortcut(shortcut: Shortcut, onTrigger: () -> Unit) {
    val dispatcher = LocalShortcutDispatcher.current
    val currentOnTrigger by rememberUpdatedState(onTrigger)

    DisposableEffect(dispatcher, shortcut) {
        val unregister = dispatcher.register(shortcut) { currentOnTrigger() }
        onDispose { unregister() }
    }
}
