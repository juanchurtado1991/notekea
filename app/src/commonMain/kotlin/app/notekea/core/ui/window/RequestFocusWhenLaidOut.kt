package app.notekea.core.ui.window

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester

/**
 * Requests focus after each of at most [frames] frames until laid out, and says whether it took. Never shown content
 * only stays unfocused, no error.
 */
suspend fun FocusRequester.requestFocusWhenLaidOut(frames: Int): Boolean {
    repeat(frames) {
        withFrameNanos { }

        val isFocused = try {
            requestFocus()
        } catch (_: IllegalStateException) {
            false
        }

        if (isFocused) return true
    }

    return false
}
