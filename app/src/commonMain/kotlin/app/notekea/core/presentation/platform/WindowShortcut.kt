package app.notekea.core.presentation.platform

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.platform.domain.Shortcut
import app.notekea.core.platform.domain.ShortcutKey
import app.notekea.core.platform.domain.ShortcutModifier
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes

private const val PREVIEW_TEXT = "Ctrl+O is handled while this is shown"

/**
 * Registers [shortcut] with the window's [ShortcutDispatcher] while this is in the composition, so it works whatever
 * has focus; [onTrigger] always runs its latest version. It draws nothing.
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

@Preview
@Composable
private fun WindowShortcutPreview() {
    NotekeaPreviewThemes {
        WindowShortcut(
            Shortcut(ShortcutKey.O, setOf(ShortcutModifier.CONTROL)),
            {}
        )

        Text(PREVIEW_TEXT)
    }
}
