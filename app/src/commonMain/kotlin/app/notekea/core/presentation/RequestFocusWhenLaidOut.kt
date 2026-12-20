package app.notekea.core.presentation

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester

/**
 * Gives the keyboard to what this requester is attached to once it is laid out, which can take a few frames after it
 * is first shown: it tries after each of at most [frames] frames and says whether it took it. What is never shown (no
 * question field without a model, no outline without headings) is no error: it only stays unfocused.
 */
suspend fun FocusRequester.requestFocusWhenLaidOut(frames: Int): Boolean {
    repeat(times = frames) {
        withFrameNanos { }

        val isFocused = try {
            requestFocus()
        } catch (_: IllegalStateException) {
            // Not attached to anything laid out yet.
            false
        }

        if (isFocused) return true
    }

    return false
}
