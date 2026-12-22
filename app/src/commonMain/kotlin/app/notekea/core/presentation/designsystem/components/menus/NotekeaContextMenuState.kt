package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

/**
 * Whether a [NotekeaContextMenuArea] is open and where. The keyboard opens it at its area's top start with [open], and
 * the menu then takes the keyboard ([isByKeyboard]).
 */
@Stable
class NotekeaContextMenuState {
    var position: Offset? by mutableStateOf(null)
        private set

    var isByKeyboard: Boolean by mutableStateOf(false)
        private set

    fun close() {
        position = null
    }

    fun open(at: Offset = Offset.Zero, byKeyboard: Boolean = false) {
        position = at
        isByKeyboard = byKeyboard
    }
}
