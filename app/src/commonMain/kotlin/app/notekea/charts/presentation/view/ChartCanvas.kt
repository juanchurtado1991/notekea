package app.notekea.charts.presentation.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartEdits
import app.notekea.charts.domain.ChartGeometry
import app.notekea.charts.domain.ChartLayout
import app.notekea.charts.domain.ChartNode
import app.notekea.charts.domain.ChartShape
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import kotlin.math.roundToInt

private const val HANDLE_RADIUS = 7f
private const val EDGE_REACH = 6f
private const val ZOOM_STEP = 1.1f
private const val DOUBLE_TAP_MILLIS = 350L
private const val DOT_SIZE = 2f
private const val DOT_EVERY = 2
private const val TEXT_CACHE = 64

/**
 * The editor's canvas on a grid of dots: a press chooses a box or an arrow (Shift adds or takes out) and a drag moves
 * every box chosen; the dot on a chosen box's right side joins it to the box it is dragged to, its corner resizes it;
 * a drag elsewhere pans, with Shift it frames boxes to choose; the wheel zooms, and a second click writes.
 */
@Composable
internal fun ChartCanvas(
    chart: Chart,
    editing: ChartEditing,
    onEdit: (ChartEdit) -> Unit,
    onDragEnd: () -> Unit,
    description: String,
    modifier: Modifier = Modifier
) {
    val paint = ChartPaint.current()
    val measurer = rememberTextMeasurer(cacheSize = TEXT_CACHE)
    val density = LocalDensity.current.density
    val current by rememberUpdatedState(newValue = chart)
    val edits by rememberUpdatedState(newValue = onEdit)
    val ended by rememberUpdatedState(newValue = onDragEnd)

    // Read as each press starts: a key of the chart would end a drag at its first move, which changes the chart.
    val gestures = modifier
        .onSizeChanged {
            editing.fit(
                size = it.toSize(),
                density = density
            )
        }
        .semantics { contentDescription = description }
        .pointerInput(Unit) {
            awaitEachGesture {
                try {
                    pressed(chart = current, editing = editing, onEdit = edits)
                } finally {
                    editing.endDrag()
                    ended()
                }
            }
        }
        .pointerInput(Unit) {
            awaitEachGesture { wheel(editing = editing) }
        }

    Canvas(modifier = gestures) {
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

        val frame = editing.framing ?: return@Canvas

        drawRect(
            color = paint.chosen,
            topLeft = frame.topLeft,
            size = frame.size,
            style = Stroke(width = 1f)
        )
    }
}

private fun DrawScope.drawGhost(shape: ChartShape, at: Offset, view: ChartView, paint: ChartPaint) {
    val size = Size(
        width = ChartLayout.WIDTH * view.scale,
        height = ChartLayout.HEIGHT * view.scale
    )

    val topLeft = at - Offset(
        x = size.width / 2,
        y = size.height / 2
    )

    val outline = outlineOf(shape = shape, topLeft = topLeft, size = size)
    drawPath(path = outline, color = paint.chosen, style = Stroke(width = 1.5f))
}

// The grid's dots in one call: one circle each was thousands of calls a frame.
private fun DrawScope.drawGrid(view: ChartView, paint: ChartPaint) {
    val step = ChartEdits.GRID * DOT_EVERY * view.scale
    if (step < DOT_SIZE * 4) return
    val dots = mutableListOf<Offset>()
    var x = view.offset.x.mod(other = step)

    while (x < size.width) {
        var y = view.offset.y.mod(other = step)

        while (y < size.height) {
            dots += Offset(x = x, y = y)
            y += step
        }

        x += step
    }

    drawPoints(
        points = dots,
        pointMode = PointMode.Points,
        color = paint.group,
        strokeWidth = DOT_SIZE,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawHandles(
    chart: Chart,
    editing: ChartEditing,
    view: ChartView,
    paint: ChartPaint
) {
    val node = singleChosen(chart = chart, editing = editing) ?: return
    val join = joinHandle(node = node, view = view)
    drawCircle(color = paint.chosen, radius = HANDLE_RADIUS, center = join)
    val corner = cornerHandle(node = node, view = view)

    if (corner != null) {
        val side = Size(
            width = HANDLE_RADIUS * 2,
            height = HANDLE_RADIUS * 2
        )

        drawRect(
            color = paint.chosen,
            topLeft = corner - Offset(x = HANDLE_RADIUS, y = HANDLE_RADIUS),
            size = side
        )
    }

    val pointer = editing.joining ?: return
    drawLine(color = paint.chosen, start = join, end = pointer, strokeWidth = 2f)
}

private fun singleChosen(chart: Chart, editing: ChartEditing): ChartNode? =
    editing.chosen.singleOrNull()?.let { chart.nodeOf(id = it) }

private fun joinHandle(node: ChartNode, view: ChartView): Offset = view.screenOf(
    x = (node.x + node.width).toFloat(),
    y = node.y + node.height / 2f
)

// The corner to resize by, when the box is tall enough on screen that it does not cover the join dot.
private fun cornerHandle(node: ChartNode, view: ChartView): Offset? {
    val isRoomy = node.height * view.scale / 2 > HANDLE_RADIUS * 4

    return view.screenOf(
        x = (node.x + node.width).toFloat(),
        y = (node.y + node.height).toFloat()
    ).takeIf { isRoomy }
}

// What a press does, by where it starts: the corner, the join dot, a box, an arrow, or nothing.
private suspend fun AwaitPointerEventScope.pressed(
    chart: Chart,
    editing: ChartEditing,
    onEdit: (ChartEdit) -> Unit
) {
    val down = awaitFirstDown()
    val view = editing.view ?: return
    val isAdding = currentEvent.keyboardModifiers.isShiftPressed
    val single = singleChosen(chart = chart, editing = editing)

    val isNear = { spot: Offset? ->
        spot != null && (down.position - spot).getDistance() <= HANDLE_RADIUS * 2
    }

    val corner = single?.let { cornerHandle(node = it, view = view) }
    val join = single?.let { joinHandle(node = it, view = view) }

    when {
        single != null && isNear(join) -> {
            join(down, single, chart, editing, onEdit)
        }

        single != null && isNear(corner) -> {
            resize(down, single, view, onEdit)
        }

        else -> {
            chooseAndDrag(
                down = down,
                chart = chart,
                editing = editing,
                onEdit = onEdit,
                isAdding = isAdding
            )
        }
    }
}

private suspend fun AwaitPointerEventScope.chooseAndDrag(
    down: PointerInputChange,
    chart: Chart,
    editing: ChartEditing,
    onEdit: (ChartEdit) -> Unit,
    isAdding: Boolean
) {
    val view = editing.view ?: return
    val at = view.canvasOf(screen = down.position)
    val node = ChartGeometry.nodeAt(chart = chart, x = at.x, y = at.y)
    val reach = EDGE_REACH / view.scale

    val edge = if (node == null) {
        ChartGeometry.edgeAt(chart = chart, x = at.x, y = at.y, reach = reach)
    } else {
        null
    }

    val id = node?.id ?: edge?.id

    editing.click(
        at = down.uptimeMillis,
        doubleTap = DOUBLE_TAP_MILLIS,
        isAdding = isAdding,
        id = id
    )

    // A box Shift took out of the choice moves nothing.
    val isMoving = node != null && node.id in editing.chosen

    val moving = chart
        .nodes
        .filter {
            it.id in editing.chosen
        }
        .takeIf { isMoving }
        .orEmpty()

    drag(down = down) { moved, delta, position ->
        when {
            moving.isNotEmpty() -> {
                onEdit(
                    ChartEdit.MoveAll(
                        moves = moving.map { moveOf(it, moved, view.scale) }
                    )
                )
            }

            edge == null &&
                node == null &&
                isAdding -> {
                editing.framing = frameOf(start = down.position, end = position)
            }

            edge == null && node == null -> {
                editing.pan(by = delta)
            }
        }
    }

    editing.framing?.let { editing.chooseIn(frame = it, isAdding = true) }
}

private suspend fun AwaitPointerEventScope.resize(
    down: PointerInputChange,
    node: ChartNode,
    view: ChartView,
    onEdit: (ChartEdit) -> Unit
) = drag(down = down) { moved, _, _ ->
    val width = node.width + (moved.x / view.scale).roundToInt()
    val height = node.height + (moved.y / view.scale).roundToInt()
    onEdit(ChartEdit.Resize(id = node.id, width = width, height = height))
}

private suspend fun AwaitPointerEventScope.join(
    down: PointerInputChange,
    node: ChartNode,
    chart: Chart,
    editing: ChartEditing,
    onEdit: (ChartEdit) -> Unit
) {
    var last = down.position

    drag(down = down) { _, _, position ->
        editing.joining = position.also { last = it }
    }

    val view = editing.view ?: return
    val at = view.canvasOf(screen = last)
    val target = ChartGeometry.nodeAt(chart = chart, x = at.x, y = at.y) ?: return
    onEdit(ChartEdit.Join(from = node.id, to = target.id))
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

private fun moveOf(node: ChartNode, moved: Offset, scale: Float): ChartEdit.Move = ChartEdit.Move(
    id = node.id,
    x = node.x + (moved.x / scale).roundToInt(),
    y = node.y + (moved.y / scale).roundToInt()
)

private suspend fun AwaitPointerEventScope.wheel(editing: ChartEditing) {
    val event = awaitPointerEvent()
    if (event.type != PointerEventType.Scroll) return
    val change = event.changes.first()
    val factor = if (change.scrollDelta.y > 0) 1 / ZOOM_STEP else ZOOM_STEP
    editing.zoom(by = factor, around = change.position)
    change.consume()
}

@Preview
@Composable
private fun ChartCanvasPreview() {
    val editing = remember {
        ChartEditing(chart = { ChartSamples.ORDERS })
    }

    NotekeaPreviewThemes {
        ChartCanvas(
            chart = ChartSamples.ORDERS,
            editing = editing,
            onEdit = {},
            onDragEnd = {},
            description = "Orders",
            modifier = Modifier.size(width = 600.dp, height = 400.dp)
        )
    }
}
