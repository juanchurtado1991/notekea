package app.notekea.core.presentation.platform

import androidx.compose.material3.Text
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
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes

private const val PREVIEW_TEXT = "Close me with the middle button"

/**
 * A middle mouse button click, as browsers and editors use for tabs; the press is consumed, other buttons are left to
 * the element.
 */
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

            // A hand moves the mouse a little as it clicks: only the release tells whether it is one.
            var next = awaitPointerEvent(PointerEventPass.Initial)
            while (next.type != PointerEventType.Release) next = awaitPointerEvent(PointerEventPass.Initial)

            val isInside = next.changes.none { it.isOutOfBounds(size, Size.Zero) }
            if (isInside) onClick()
        }
    }
}

@Preview
@Composable
private fun onMiddleClickPreview() {
    NotekeaPreviewThemes {
        Text(PREVIEW_TEXT, Modifier.onMiddleClick {})
    }
}
