package app.notekea.core.presentation.platform

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes

private const val PREVIEW_TEXT = "Saves before the window closes while this is shown"

/**
 * The window closing waits for [action] while in the composition: work with no text of the person's to lose, so one
 * that takes too long is left behind. For what keeps their text, [KeepBeforeWindowClose].
 */
@Composable
fun BeforeWindowClose(action: suspend () -> Unit) {
    RegisterBeforeWindowClose(true) {
        action()
        true
    }
}

/**
 * Registers [action] with the window's [WindowCloseGuard] while in the composition, so closing the window waits for it,
 * and asks first when it says that the person's text could not be kept, or takes too long to say; the latest [action]
 * always runs.
 */
@Composable
fun KeepBeforeWindowClose(action: suspend () -> Boolean) = RegisterBeforeWindowClose(false, action)

@Composable
private fun RegisterBeforeWindowClose(isKeptWhenLate: Boolean, action: suspend () -> Boolean) {
    val guard = LocalWindowCloseGuard.current
    val currentAction by rememberUpdatedState(action)

    DisposableEffect(guard) {
        val unregister = guard.register(isKeptWhenLate) { currentAction() }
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
