package app.notekea.charts.presentation.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.rememberTextMeasurer
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartGeometry
import kotlin.math.roundToInt

private const val HANDLE_RADIUS = 7f
private const val EDGE_REACH = 6f
private const val ZOOM_STEP = 1.1f
private const val MIN_SCALE = 0.25f
private const val MAX_SCALE = 3f
private const val DOUBLE_TAP_MILLIS = 350L

/**
 * The editor's canvas: a press on a box chooses it and a drag moves it; the dot on a chosen box's right side, dragged
 * to another box, joins them; a drag elsewhere pans, the wheel zooms, and a second click on a box writes in it.
 */
@Composable
internal fun ChartCanvas(
    chart: Chart,
    editing: ChartEditing,
    onEdit: (ChartEdit) -> Unit,
    modifier: Modifier = Modifier
) {
    val paint = chartPaint()
    val measurer = rememberTextMeasurer()

    val gestures = modifier
        .pointerInput(chart) {
            awaitEachGesture { pressed(chart = chart, editing = editing, onEdit = onEdit) }
        }
        .pointerInput(Unit) {
            awaitEachGesture { wheel(editing = editing) }
        }

    Canvas(modifier = gestures) {
        editing.fit(size = size)
        val view = editing.view ?: return@Canvas

        drawChart(
            chart = chart,
            view = view,
            paint = paint,
            measurer = measurer,
            chosen = setOfNotNull(editing.chosen)
        )

        drawJoin(chart = chart, editing = editing, view = view, paint = paint)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawJoin(
    chart: Chart,
    editing: ChartEditing,
    view: ChartView,
    paint: ChartPaint
) {
    val node = editing.chosen?.let { chart.nodeOf(id = it) } ?: return

    val handle = view.screenOf(
        x = (node.x + node.width).toFloat(),
        y = node.y + node.height / 2f
    )

    drawCircle(color = paint.chosen, radius = HANDLE_RADIUS, center = handle)
    val pointer = editing.joining ?: return
    drawLine(color = paint.chosen, start = handle, end = pointer, strokeWidth = 2f)
}

// One press, as it ends: a join, a move, a pan, or a click that chooses (twice on a box: writes in it).
private suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.pressed(
    chart: Chart,
    editing: ChartEditing,
    onEdit: (ChartEdit) -> Unit
) {
    val down = awaitFirstDown()
    val view = editing.view ?: return
    val at = view.canvasOf(screen = down.position)
    val chosen = editing.chosen?.let { chart.nodeOf(id = it) }

    val handle = chosen?.let {
        view.screenOf(
            x = (it.x + it.width).toFloat(),
            y = it.y + it.height / 2f
        )
    }

    val isJoin = handle != null && (down.position - handle).getDistance() <= HANDLE_RADIUS * 2
    val node = if (isJoin) chosen else ChartGeometry.nodeAt(chart = chart, x = at.x, y = at.y)

    val edge = if (node == null) {
        ChartGeometry.edgeAt(
            chart = chart,
            x = at.x,
            y = at.y,
            reach = EDGE_REACH / view.scale
        )
    } else {
        null
    }

    editing.choose(
        id = node?.id ?: edge?.id,
        at = down.uptimeMillis,
        doubleTap = DOUBLE_TAP_MILLIS
    )

    var moved = Offset.Zero
    var last = down.position

    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == down.id } ?: break
        if (!change.pressed) break
        val delta = change.positionChange()
        moved += delta
        last = change.position
        change.consume()

        when {
            isJoin -> editing.joining = last
            node != null -> onEdit(moveOf(node = node, moved = moved, scale = view.scale))
            else -> editing.pan(by = delta)
        }
    }

    if (isJoin && node != null) {
        val target = view.canvasOf(screen = last).let {
            ChartGeometry.nodeAt(chart = chart, x = it.x, y = it.y)
        }

        target?.let { onEdit(ChartEdit.Join(from = node.id, to = it.id)) }
        editing.joining = null
    }
}

private fun moveOf(
    node: app.notekea.charts.domain.ChartNode,
    moved: Offset,
    scale: Float
): ChartEdit = ChartEdit.Move(
    id = node.id,
    x = node.x + (moved.x / scale).roundToInt(),
    y = node.y + (moved.y / scale).roundToInt()
)

private suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.wheel(
    editing: ChartEditing
) {
    val event = awaitPointerEvent()
    if (event.type != PointerEventType.Scroll) return
    val change = event.changes.first()
    val factor = if (change.scrollDelta.y > 0) 1 / ZOOM_STEP else ZOOM_STEP

    editing.zoom(
        by = factor,
        around = change.position,
        range = MIN_SCALE..MAX_SCALE
    )

    change.consume()
}
