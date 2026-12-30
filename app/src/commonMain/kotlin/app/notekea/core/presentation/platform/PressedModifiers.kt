package app.notekea.core.presentation.platform

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput

/** On macOS Ctrl+click is a right click, so `Mod` there is Cmd or Ctrl; lets a link-only handler detect `Mod+click`. */
class PressedModifiers {
    var isModPressed: Boolean = false
        private set

    var isShiftPressed: Boolean = false
        private set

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
