package app.notekea.core.presentation.platform

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Remembers whether the last press inside an element held `Mod` (Cmd or Ctrl on macOS, since Ctrl+click there is a
 * right click) or Shift, so a click handler that only gets a link can still tell a `Mod+click`.
 */
class PressedModifiers {
    var isModPressed: Boolean = false
        private set

    var isShiftPressed: Boolean = false
        private set

    /** The modifier that reads every press inside the element before anything handles it; nothing is consumed. */
    fun tracking(): Modifier = Modifier.pointerInput(this) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)

                if (event.type == PointerEventType.Press) {
                    isModPressed =
                        event.keyboardModifiers.isCtrlPressed ||
                        event.keyboardModifiers.isMetaPressed

                    isShiftPressed = event.keyboardModifiers.isShiftPressed
                }
            }
        }
    }
}
