package app.notekea.editor.presentation.outline

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester

/**
 * How `Mod+Shift+O` reaches the active pane's outline: its list takes the keyboard from [requester], and while the
 * outline is a button on the toolbar, each request ([opens] counts them) opens it first.
 */
@Stable
class OutlineFocus {
    val requester = FocusRequester()

    var opens by mutableIntStateOf(value = 0)
        private set

    /** Opens the outline if it is a button, then gives its list the keyboard once it is laid out. */
    suspend fun focus() {
        opens++

        repeat(times = FOCUS_FRAMES) {
            withFrameNanos { }

            try {
                if (requester.requestFocus()) return
            } catch (_: IllegalStateException) {
                // Not laid out yet, or the note has no headings, so there is no list to focus.
            }
        }
    }

    private companion object {
        const val FOCUS_FRAMES = 4
    }
}
