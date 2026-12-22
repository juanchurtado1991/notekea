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
 * Provided by the window root. Null outside a window: a shared default would let a click in one composition hide every
 * other's focus rings.
 */
val LocalFocusVisibility = staticCompositionLocalOf<FocusVisibility?> { null }

/**
 * Feeds this content's keys and clicks into [visibility]: on a window's, a dialog's and a menu's root; null follows
 * nothing.
 */
fun Modifier.followsFocusInput(visibility: FocusVisibility?): Modifier {
    if (visibility == null) return this

    return this
        .onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown) visibility.isKeyboard = true
            false
        }.pointerInput(visibility) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type == PointerEventType.Press) visibility.isKeyboard = false
                }
            }
        }
}
