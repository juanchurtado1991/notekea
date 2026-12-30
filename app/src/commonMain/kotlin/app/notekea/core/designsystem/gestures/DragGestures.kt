package app.notekea.core.designsystem.gestures

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope

/** [onCancel] also ends a drag whose element leaves half way or restarts its input with another key. */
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
