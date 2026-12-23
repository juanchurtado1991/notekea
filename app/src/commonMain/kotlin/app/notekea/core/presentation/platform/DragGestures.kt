package app.notekea.core.presentation.platform

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope

/**
 * Compose's own drags, whose [onCancel] also ends one its element leaves half way: gone from the screen, or its input
 * started again with another key.
 */
suspend fun PointerInputScope.detectDragsToEnd(
    onStart: (Offset) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
    onDrag: (change: PointerInputChange, amount: Offset) -> Unit
) {
    var isDragging = false

    try {
        detectDragGestures(
            {
                isDragging = true
                onStart(it)
            },
            {
                isDragging = false
                onEnd()
            },
            {
                isDragging = false
                onCancel()
            },
            onDrag
        )
    } finally {
        if (isDragging) onCancel()
    }
}
