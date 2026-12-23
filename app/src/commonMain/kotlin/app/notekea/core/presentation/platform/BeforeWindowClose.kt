package app.notekea.core.presentation.platform

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes

private const val PREVIEW_TEXT = "Saves before the window closes while this is shown"

/** [KeepBeforeWindowClose] for work with no text of the person's to lose. */
@Composable
fun BeforeWindowClose(action: suspend () -> Unit) {
    KeepBeforeWindowClose {
        action()
        true
    }
}

/**
 * Registers [action] with the window's [WindowCloseGuard] while in the composition, so closing the window waits for it,
 * and asks first when it says that text could not be kept; the latest [action] always runs.
 */
@Composable
fun KeepBeforeWindowClose(action: suspend () -> Boolean) {
    val guard = LocalWindowCloseGuard.current
    val currentAction by rememberUpdatedState(action)

    DisposableEffect(guard) {
        val unregister = guard.register { currentAction() }
        onDispose { unregister() }
    }
}

/** The handlers registered with [part] run with the window's while in the composition. */
@Composable
fun KeepBeforeWindowClose(part: WindowCloseGuard) {
    val guard = LocalWindowCloseGuard.current

    DisposableEffect(guard, part) {
        val unregister = guard.register(part)
        onDispose { unregister() }
    }
}

@Preview
@Composable
private fun BeforeWindowClosePreview() {
    NotekeaPreviewThemes {
        BeforeWindowClose({})
        Text(PREVIEW_TEXT)
    }
}

@Preview
@Composable
private fun KeepBeforeWindowClosePreview() {
    NotekeaPreviewThemes {
        KeepBeforeWindowClose { true }
        Text(PREVIEW_TEXT)
    }
}
