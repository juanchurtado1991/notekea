package app.notekea.core.presentation

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType

@OptIn(InternalComposeUiApi::class)
fun keyDown(
    key: Key,
    isShiftPressed: Boolean = false
): KeyEvent = KeyEvent(key, KeyEventType.KeyDown, isShiftPressed = isShiftPressed)

@OptIn(InternalComposeUiApi::class)
fun keyUp(key: Key): KeyEvent = KeyEvent(key, KeyEventType.KeyUp)

@OptIn(InternalComposeUiApi::class)
fun ctrlKeyDown(key: Key, isShiftPressed: Boolean = false): KeyEvent = KeyEvent(
    key,
    KeyEventType.KeyDown,
    isCtrlPressed = true,
    isShiftPressed = isShiftPressed
)
