package app.notekea.charts.presentation.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.rememberTextMeasurer
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartEdits
import app.notekea.charts.domain.ChartGeometry
import app.notekea.charts.domain.ChartLayout
import app.notekea.charts.domain.ChartNode
import app.notekea.charts.domain.ChartShape
import kotlin.math.roundToInt

private const val HANDLE_RADIUS = 7f
private const val EDGE_REACH = 6f
private const val ZOOM_STEP = 1.1f
private const val MIN_SCALE = 0.25f
private const val MAX_SCALE = 3f
private const val DOUBLE_TAP_MILLIS = 350L
private const val DOT_RADIUS = 1f
private const val DOT_EVERY = 2

/**
 * The editor's canvas on a grid of dots: a press chooses a box or an arrow (Shift adds to the choice) and a drag moves
 * every box chosen; the dot on a chosen box's right side joins it to the box it is dragged to, its corner resizes it;
 * a drag elsewhere pans, with Shift it frames boxes to choose; the wheel zooms, and a second click writes.
 */
@Composable
internal fun ChartCanvas(
    chart: Chart,
    editing: ChartEditing,
    actions: ChartEditorActions,
    modifier: Modifier = Modifier
) {
    val paint = chartPaint()
    val measurer = rememberTextMeasurer()
    val current by rememberUpdatedState(newValue = chart)

    // Read as each press starts: a key of the chart would end a drag at its first move, which changes the chart.
    val gestures = modifier
        .pointerInput(Unit) {
            awaitEachGesture { pressed(chart = current, editing = editing, actions = actions) }
        }
        .pointerInput(Unit) {
            awaitEachGesture { wheel(editing = editing) }
        }

    Canvas(modifier = gestures) {
        editing.fit(size = size)
        val view = editing.view ?: return@Canvas
        drawGrid(view = view, paint = paint)

        drawChart(
            chart = chart,
            view = view,
            paint = paint,
            measurer = measurer,
            chosen = editing.chosen
        )

        drawHandles(chart = chart, editing = editing, view = view, paint = paint)

        editing.dropping?.let { (shape, at) ->
            drawGhost(shape = shape, at = at, view = view, paint = paint)
        }

        editing.framing?.let {
            drawRect(color = paint.chosen, topLeft = it.topLeft, size = it.size, style = Stroke(1f))
        }
    }
}

private fun DrawScope.drawGhost(shape: ChartShape, at: Offset, view: ChartView, paint: ChartPaint) {
    val size = Size(
        width = ChartLayout.WIDTH * view.scale,
        height = ChartLayout.HEIGHT * view.scale
    )

    val outline = outlineOf(
        shape = shape,
        topLeft = at - Offset(size.width / 2, size.height / 2),
        size = size
    )

    drawPath(path = outline, color = paint.chosen, style = Stroke(width = 1.5f))
}

private fun DrawScope.drawGrid(view: ChartView, paint: ChartPaint) {
    val step = ChartEdits.GRID * DOT_EVERY * view.scale
    if (step < DOT_RADIUS * 6) return
    var x = view.offset.x.mod(other = step)

    while (x < size.width) {
        var y = view.offset.y.mod(other = step)

        while (y < size.height) {
            drawCircle(
                color = paint.group,
                radius = DOT_RADIUS,
                center = Offset(x = x, y = y)
            )

            y += step
        }

        x += step
    }
}

private fun DrawScope.drawHandles(
    chart: Chart,
    editing: ChartEditing,
    view: ChartView,
    paint: ChartPaint
) {
    val node = singleChosen(chart = chart, editing = editing) ?: return
    val join = joinHandle(node = node, view = view)
    val corner = cornerHandle(node = node, view = view)
    drawCircle(color = paint.chosen, radius = HANDLE_RADIUS, center = join)

    drawRect(
        color = paint.chosen,
        topLeft = corner - Offset(HANDLE_RADIUS, HANDLE_RADIUS),
        size = androidx.compose.ui.geometry.Size(HANDLE_RADIUS * 2, HANDLE_RADIUS * 2)
    )

    val pointer = editing.joining ?: return
    drawLine(color = paint.chosen, start = join, end = pointer, strokeWidth = 2f)
}

private fun singleChosen(chart: Chart, editing: ChartEditing): ChartNode? =
    editing.chosen.singleOrNull()?.let { chart.nodeOf(id = it) }

private fun joinHandle(node: ChartNode, view: ChartView): Offset = view.screenOf(
    x = (node.x + node.width).toFloat(),
    y = node.y + node.height / 2f
)

private fun cornerHandle(node: ChartNode, view: ChartView): Offset = view.screenOf(
    x = (node.x + node.width).toFloat(),
    y = (node.y + node.height).toFloat()
)

// What a press does, by where it starts: the corner, the join dot, a box, an arrow, or nothing.
private suspend fun AwaitPointerEventScope.pressed(
    chart: Chart,
    editing: ChartEditing,
    actions: ChartEditorActions
) {
    val down = awaitFirstDown()
    val view = editing.view ?: return
    val isAdding = currentEvent.keyboardModifiers.isShiftPressed
    val single = singleChosen(chart = chart, editing = editing)

    val isNear = { spot: Offset ->
        (down.position - spot).getDistance() <= HANDLE_RADIUS * 2
    }

    when {
        single != null && isNear(cornerHandle(node = single, view = view)) -> {
            resize(down, single, view, actions)
        }

        single != null && isNear(joinHandle(node = single, view = view)) -> {
            join(down, single, chart, editing, actions)
        }

        else -> {
            chooseAndDrag(
                down = down,
                chart = chart,
                editing = editing,
                actions = actions,
                isAdding = isAdding
            )
        }
    }

    actions.onDragEnd()
}

private suspend fun AwaitPointerEventScope.chooseAndDrag(
    down: PointerInputChange,
    chart: Chart,
    editing: ChartEditing,
    actions: ChartEditorActions,
    isAdding: Boolean
) {
    val view = editing.view ?: return
    val at = view.canvasOf(screen = down.position)
    val node = ChartGeometry.nodeAt(chart = chart, x = at.x, y = at.y)

    val edge = if (node == null) {
        ChartGeometry.edgeAt(chart, at.x, at.y, reach = EDGE_REACH / view.scale)
    } else {
        null
    }

    editing.click(
        at = down.uptimeMillis,
        doubleTap = DOUBLE_TAP_MILLIS,
        isAdding = isAdding,
        id = node?.id ?: edge?.id
    )

    val moving = chart
        .nodes
        .filter {
            it.id in editing.chosen
        }
        .takeIf { node != null }
        .orEmpty()

    drag(down = down) { moved, delta, position ->
        when {
            moving.isNotEmpty() -> {
                moving.forEach {
                    actions.onEdit(moveOf(node = it, moved = moved, scale = view.scale))
                }
            }

            edge == null && isAdding -> {
                editing.framing = frameOf(start = down.position, end = position)
            }

            edge == null -> {
                editing.pan(by = delta)
            }
        }
    }

    editing.framing?.let { editing.chooseIn(frame = it, isAdding = true) }
    editing.framing = null
}

private suspend fun AwaitPointerEventScope.resize(
    down: PointerInputChange,
    node: ChartNode,
    view: ChartView,
    actions: ChartEditorActions
) = drag(down = down) { moved, _, _ ->
    val width = node.width + (moved.x / view.scale).roundToInt()
    val height = node.height + (moved.y / view.scale).roundToInt()
    actions.onEdit(ChartEdit.Resize(id = node.id, width = width, height = height))
}

private suspend fun AwaitPointerEventScope.join(
    down: PointerInputChange,
    node: ChartNode,
    chart: Chart,
    editing: ChartEditing,
    actions: ChartEditorActions
) {
    var last = down.position

    drag(down = down) { _, _, position ->
        editing.joining = position.also { last = it }
    }

    editing.joining = null
    val view = editing.view ?: return
    val at = view.canvasOf(screen = last)
    val target = ChartGeometry.nodeAt(chart = chart, x = at.x, y = at.y) ?: return
    actions.onEdit(ChartEdit.Join(from = node.id, to = target.id))
}

// Follows the pointer that went [down] until it is let go: [onMove] gets how far it moved, the last step and where.
private suspend fun AwaitPointerEventScope.drag(
    down: PointerInputChange,
    onMove: (moved: Offset, delta: Offset, position: Offset) -> Unit
) {
    var moved = Offset.Zero

    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return
        if (!change.pressed) return
        val delta = change.positionChange()
        moved += delta
        change.consume()
        onMove(moved, delta, change.position)
    }
}

private fun frameOf(start: Offset, end: Offset): Rect = Rect(
    left = minOf(start.x, end.x),
    top = minOf(start.y, end.y),
    right = maxOf(start.x, end.x),
    bottom = maxOf(start.y, end.y)
)

private fun moveOf(node: ChartNode, moved: Offset, scale: Float): ChartEdit = ChartEdit.Move(
    id = node.id,
    x = node.x + (moved.x / scale).roundToInt(),
    y = node.y + (moved.y / scale).roundToInt()
)

private suspend fun AwaitPointerEventScope.wheel(editing: ChartEditing) {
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
