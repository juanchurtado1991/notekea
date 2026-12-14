package app.notekea.core.presentation.designsystem.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

/**
 * The window's [FocusVisibility], given by its root and read by every [focusBorder]. None outside a window: a default
 * one would be shared by every composition, and a click in one would hide the focus rings of all the others.
 */
val LocalFocusVisibility = staticCompositionLocalOf<FocusVisibility?> { null }

/**
 * Follows the keys and clicks inside this content into [visibility]: put on a window's root, a dialog's and a menu's,
 * each a root of its own; none (outside a window) follows nothing.
 */
fun Modifier.followsFocusInput(visibility: FocusVisibility?): Modifier {
    if (visibility == null) return this

    return this
        .onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown) visibility.isKeyboard = true
            false
        }
        .pointerInput(visibility) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    if (event.type == PointerEventType.Press) visibility.isKeyboard = false
                }
            }
        }
}
