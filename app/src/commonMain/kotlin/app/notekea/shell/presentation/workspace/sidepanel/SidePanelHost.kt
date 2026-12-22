package app.notekea.shell.presentation.workspace.sidepanel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import app.notekea.core.presentation.requestFocusWhenLaidOut
import app.notekea.editor.presentation.outline.OutlineFocus
import app.notekea.shell.presentation.workspace.WorkspaceIntent

/**
 * Whether a narrow window floats the side panel over the notes ([isOverlay]), open only while used ([isOverlayOpen]).
 */
@Stable
class SidePanelHost(
    private val send: (WorkspaceIntent.SidePanel) -> Unit,
    val chat: @Composable (inputFocus: FocusRequester) -> Unit = {}
) {
    val outline = OutlineFocus()
    val chatFocus = FocusRequester()
    var isOverlay by mutableStateOf(false)
    var isOverlayOpen by mutableStateOf(false)

    /** Sends [intent] through [send], except toggling a floating panel, which only opens or closes it here. */
    fun onIntent(intent: WorkspaceIntent.SidePanel) {
        val isOverlayToggle = intent == WorkspaceIntent.OnSidePanelToggle && isOverlay
        if (isOverlayToggle) isOverlayOpen = !isOverlayOpen else send(intent)
    }

    suspend fun focusOutline() {
        outline.focus()
    }

    /** Opens a floating panel, then focuses the question field once laid out, which may take a few frames. */
    suspend fun focusChat() {
        if (isOverlay) isOverlayOpen = true
        chatFocus.requestFocusWhenLaidOut(FOCUS_FRAMES)
    }

    companion object {
        private const val FOCUS_FRAMES = 4
    }
}
