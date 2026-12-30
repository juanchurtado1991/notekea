package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInput

@Composable
fun Modifier.onMiddleClick(onClick: () -> Unit): Modifier {
    val currentOnClick by rememberUpdatedState(onClick)

    return pointerInput(Unit) { awaitMiddleClicks { currentOnClick() } }
}

private suspend fun PointerInputScope.awaitMiddleClicks(onClick: () -> Unit) {
    awaitPointerEventScope {
        while (true) {
            val press = awaitPointerEvent(PointerEventPass.Initial)

            val isOtherEvent = press.type != PointerEventType.Press || !press.buttons.isTertiaryPressed

            if (isOtherEvent) continue

            press.changes.forEach { it.consume() }

            // A hand moves the mouse a little while clicking: only the release tells whether it is a click.
            var next = awaitPointerEvent(PointerEventPass.Initial)
            while (next.type != PointerEventType.Release) next = awaitPointerEvent(PointerEventPass.Initial)

            val isInside = next.changes.none { it.isOutOfBounds(size, Size.Zero) }
            if (isInside) onClick()
        }
    }
}
