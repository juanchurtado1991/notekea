package app.notekea.core.presentation.designsystem.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput

/** The window's [FocusVisibility], given by its root and read by every [focusBorder]. */
val LocalFocusVisibility = staticCompositionLocalOf { FocusVisibility() }

/**
 * Follows the keys and clicks inside this content into [visibility]: put on a window's root, a dialog's and a menu's,
 * each a root of its own.
 */
fun Modifier.followsFocusInput(visibility: FocusVisibility): Modifier = this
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
