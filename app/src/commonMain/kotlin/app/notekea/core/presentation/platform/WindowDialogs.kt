package app.notekea.core.presentation.platform

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** [asked] counts requests: macOS menus stay reachable over the dialog and can ask again for the one shown. */
@Stable
class WindowDialogs {
    var shown by mutableStateOf<WindowDialog?>(null)
        private set

    var asked by mutableIntStateOf(0)
        private set

    fun show(dialog: WindowDialog) {
        shown = dialog
        asked++
    }

    fun close() {
        shown = null
    }
}
