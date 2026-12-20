package app.notekea.shell.presentation.workspace.sidepanel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import app.notekea.editor.presentation.outline.OutlineFocus
import app.notekea.shell.presentation.workspace.WorkspaceIntent

/**
 * How the screen holds the side panel: the active pane's [outline] and the [chatFocus] that `Mod+Shift+O` and `Mod+L`
 * give the keyboard to, and whether a narrow window floats it over the notes ([isOverlay]), open only while used
 * ([isOverlayOpen]). [chat] draws the chat.
 */
@Stable
class SidePanelHost(
    private val send: (WorkspaceIntent.SidePanel) -> Unit,
    val chat: @Composable (inputFocus: FocusRequester) -> Unit = {}
) {
    val outline = OutlineFocus()
    val chatFocus = FocusRequester()
    var isOverlay by mutableStateOf(value = false)
    var isOverlayOpen by mutableStateOf(value = false)

    /**
     * Sends a side panel request through [send], except showing or hiding the panel while it floats, which only
     * opens or closes it here: the panel the user keeps beside the notes is the tabs'.
     */
    fun onIntent(intent: WorkspaceIntent.SidePanel) {
        val isOverlayToggle = intent == WorkspaceIntent.OnSidePanelToggle && isOverlay
        if (isOverlayToggle) isOverlayOpen = !isOverlayOpen else send(intent)
    }

    /** Opens the active pane's outline at the note's edge and gives it the keyboard. */
    suspend fun focusOutline() {
        outline.focus()
    }

    /**
     * Opens the panel if it floats, then gives the chat's question field the keyboard once it is laid out, which may
     * take a few frames when the panel was hidden.
     */
    suspend fun focusChat() {
        if (isOverlay) isOverlayOpen = true

        repeat(times = FOCUS_FRAMES) {
            withFrameNanos { }

            try {
                chatFocus.requestFocus()
                return
            } catch (_: IllegalStateException) {
                // Not laid out yet, or no model: the chat shows its notice, with no question field.
            }
        }
    }

    companion object {
        private const val FOCUS_FRAMES = 4
    }
}
