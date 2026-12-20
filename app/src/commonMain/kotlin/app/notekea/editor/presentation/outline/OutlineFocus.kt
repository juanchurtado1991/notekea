package app.notekea.editor.presentation.outline

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import app.notekea.core.presentation.requestFocusWhenLaidOut

/**
 * How `Mod+Shift+O` reaches the active pane's outline: each request ([opens] counts them) opens its card at the page's
 * edge, whose list then takes the keyboard from [requester].
 */
@Stable
class OutlineFocus {
    val requester = FocusRequester()

    var opens by mutableIntStateOf(value = 0)
        private set

    /** Opens the outline's card, then gives its list the keyboard once it is laid out. */
    suspend fun focus() {
        opens++
        requester.requestFocusWhenLaidOut(frames = FOCUS_FRAMES)
    }

    private companion object {
        const val FOCUS_FRAMES = 4
    }
}
