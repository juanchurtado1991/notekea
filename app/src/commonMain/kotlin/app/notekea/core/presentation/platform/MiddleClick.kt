package app.notekea.core.presentation.platform

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInput

/**
 * A middle mouse button click, as browsers and editors use for tabs; the press is consumed, other buttons are left to
 * the element.
 */
fun Modifier.onMiddleClick(onClick: () -> Unit): Modifier = pointerInput(onClick) {
    awaitPointerEventScope {
        while (true) {
            val press = awaitPointerEvent(PointerEventPass.Initial)

            val isOtherEvent = press.type != PointerEventType.Press || !press.buttons.isTertiaryPressed

            if (isOtherEvent) continue

            press.changes.forEach { it.consume() }

            val release = awaitPointerEvent(PointerEventPass.Initial)
            if (release.type == PointerEventType.Release) onClick()
        }
    }
}
