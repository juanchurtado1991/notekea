package app.notekea.editor.presentation.view

import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed

/** Whether Ctrl, Alt or Meta is held: a shortcut, not a key that writes or moves by itself. Shift is not one. */
internal val KeyEvent.hasCommandKey: Boolean
    get() =
        isCtrlPressed || isAltPressed || isMetaPressed
