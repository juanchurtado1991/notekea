package app.notekea.feature.editor.presentation.outline

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import app.notekea.core.ui.window.requestFocusWhenLaidOut

@Stable
class OutlineFocus {
    val requester = FocusRequester()

    var opens by mutableIntStateOf(0)
        private set

    suspend fun focus() {
        opens++
        requester.requestFocusWhenLaidOut(FOCUS_FRAMES)
    }

    private companion object {
        const val FOCUS_FRAMES = 4
    }
}
