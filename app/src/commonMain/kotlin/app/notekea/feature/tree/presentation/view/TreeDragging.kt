package app.notekea.feature.tree.presentation.view

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.tree.domain.tree.TreeDrop
import app.notekea.feature.tree.domain.tree.TreeRow

private const val DRAG_START_DP = 6

internal fun Modifier.treeDrag(
    row: TreeRow,
    rows: () -> List<TreeRow>,
    list: LazyListState,
    drag: TreeDragState,
    onDrop: (path: RelativePath, folder: RelativePath) -> Unit
): Modifier = pointerInput(row.path) {
    // Nothing is consumed until the pointer passes DRAG_START_DP, so a click that moves slightly still clicks.
    val startDistance = DRAG_START_DP.dp.toPx()
    var pressedAt = 0f
    var moved = Offset.Zero

    fun start(offset: Offset) {
        pressedAt = list.offsetOf(row = row) + offset.y
        moved = Offset.Zero
    }

    fun drop() {
        val target = drag.target
        drag.end()
        if (target != null) onDrop(row.path, target)
    }

    fun move(change: PointerInputChange, amount: Offset) {
        moved += amount
        val isDragging = drag.dragged == row.path
        val isStillAClick = !isDragging && moved.getDistance() < startDistance
        if (isStillAClick) return

        if (!isDragging) {
            drag.start(row.path, pressedAt + moved.y)
        } else {
            drag.y += amount.y
        }

        change.consume()

        val over = list.layoutInfo.visibleItemsInfo.firstOrNull {
            drag.y >= it.offset && drag.y < it.offset + it.size
        }

        drag.target = TreeDrop.folderFor(
            row.path,
            over?.let { item ->
                rows().firstOrNull { it.path.value == item.key }
            }
        )
    }

    // Written by hand: detectDragGestures consumes the move that passes the slop, which cancels the click.
    awaitEachGesture {
        val down = awaitFirstDown(false)
        if (!currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
        start(down.position)

        try {
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break

                if (!change.pressed) {
                    drop()
                    break
                }

                move(change, change.positionChange())
            }
        } finally {
            drag.end()
        }
    }
}

private fun LazyListState.offsetOf(row: TreeRow): Int = layoutInfo
    .visibleItemsInfo
    .firstOrNull { it.key == row.path.value }
    ?.offset ?: 0
