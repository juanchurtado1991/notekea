package app.notekea.core.designsystem.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/** For work with none of the person's text to lose: one too slow is left behind. */
@Composable
fun BeforeWindowClose(action: suspend () -> Unit) {
    RegisterBeforeWindowClose(true) {
        action()
        true
    }
}

/** Closing waits for [action], and asks first if it reports the text was not kept or takes too long. */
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

@Composable
fun KeepBeforeWindowClose(part: WindowCloseGuard) {
    val guard = LocalWindowCloseGuard.current

    DisposableEffect(guard, part) {
        val unregister = guard.register(part)
        onDispose { unregister() }
    }
}
