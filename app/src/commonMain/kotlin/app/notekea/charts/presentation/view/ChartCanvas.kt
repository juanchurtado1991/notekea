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
    val measurer = rememberTextMeasurer(TEXT_CACHE)
    val density = LocalDensity.current.density
    val current by rememberUpdatedState(chart)
    val edits by rememberUpdatedState(onEdit)
    val ended by rememberUpdatedState(onDragEnd)

    // Read as each press starts: a key of the chart would end a drag at its first move, which changes the chart.
    val gestures = modifier
        .onSizeChanged {
            editing.fit(
                it.toSize(),
                density
            )
        }.semantics { contentDescription = description }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()

                try {
                    pressed(down, current, editing) { edits(it) }
                } finally {
                    editing.endDrag()
                    ended()
                }
            }
        }.pointerInput(Unit) {
            awaitEachGesture { wheel(editing) }
        }

    Canvas(gestures) {
        val view = editing.view ?: return@Canvas
        drawGrid(view, paint)

        drawChart(
            chart,
            view,
            paint,
            measurer,
            editing.chosen,
            editing.writing
        )

        drawHandles(chart, editing, view, paint)

        editing.dropping?.let { (shape, at) ->
            drawGhost(shape, at, view, paint)
        }

        val frame = editing.framing ?: return@Canvas

        drawRect(
            paint.chosen,
            frame.topLeft,
            frame.size,
            style = Stroke(1f)
        )
    }
}

private fun DrawScope.drawGhost(shape: ChartShape, at: Offset, view: ChartView, paint: ChartPaint) {
    val size = Size(
        ChartLayout.WIDTH * view.scale,
        ChartLayout.HEIGHT * view.scale
    )

    val topLeft = at - Offset(
        size.width / 2,
        size.height / 2
    )

    val outline = outlineOf(shape, topLeft, size)
    drawPath(outline, paint.chosen, style = Stroke(1.5f))
}

// The grid's dots in one call: one circle each was thousands of calls a frame.
private fun DrawScope.drawGrid(view: ChartView, paint: ChartPaint) {
    val step = ChartEdits.GRID * DOT_EVERY * view.scale
    if (step < DOT_SIZE * 4) return
    val dots = mutableListOf<Offset>()
    var x = view.offset.x.mod(step)

    while (x < size.width) {
        var y = view.offset.y.mod(step)

        while (y < size.height) {
            dots += Offset(x, y)
            y += step
        }

        x += step
    }

    drawPoints(
        dots,
        PointMode.Points,
        paint.group,
        DOT_SIZE,
        StrokeCap.Round
    )
}

private fun DrawScope.drawHandles(
    chart: Chart,
    editing: ChartEditing,
    view: ChartView,
    paint: ChartPaint
) {
    val node = singleChosen(chart, editing) ?: return

    joinHandles(node = node, view = view).values.forEach {
        drawCircle(paint.chosen, HANDLE_RADIUS, it)
    }

    val corner = cornerHandle(node, view)

    if (corner != null) {
        val side = Size(
            HANDLE_RADIUS * 2,
            HANDLE_RADIUS * 2
        )

        drawRect(
            paint.chosen,
            corner - Offset(HANDLE_RADIUS, HANDLE_RADIUS),
            side
        )
    }

    val join = editing.joining ?: return
    drawLine(paint.chosen, join.start, join.end, 2f)

    if (join.target != null) {
        drawCircle(paint.chosen, HANDLE_RADIUS, join.end)
    }
}

private fun singleChosen(chart: Chart, editing: ChartEditing): ChartNode? =
    editing.chosen.singleOrNull()?.let { chart.nodeOf(it) }

// The corner to resize by, when the box is tall enough on screen that it does not cover the side dots.
private fun cornerHandle(node: ChartNode, view: ChartView): Offset? {
    val isRoomy = node.height * view.scale / 2 > HANDLE_RADIUS * 4

    return view
        .screenOf(
            x = (node.x + node.width).toFloat(),
            y = (node.y + node.height).toFloat()
        ).takeIf { isRoomy }
}

// What the press [down] does, by where it starts: the corner, a side's dot, a box, an arrow, or nothing.
private suspend fun AwaitPointerEventScope.pressed(
    down: PointerInputChange,
    chart: Chart,
    editing: ChartEditing,
    onEdit: (ChartEdit) -> Unit
) {
    val view = editing.view ?: return
    val isAdding = currentEvent.keyboardModifiers.isShiftPressed
    val single = singleChosen(chart, editing)

    val isNear = { spot: Offset? ->
        spot != null && (down.position - spot).getDistance() <= HANDLE_RADIUS * 2
    }

    val corner = single?.let { cornerHandle(it, view) }

    val side = single?.let { node ->
        joinHandles(node = node, view = view)
            .entries
            .firstOrNull { isNear(it.value) }
            ?.key
    }

    when {
        single != null && side != null -> {
            join(down, single, side, chart, editing, onEdit)
        }

        single != null && isNear(corner) -> {
            resize(down, single, view, onEdit)
        }

        else -> {
            chooseAndDrag(
                down,
                chart,
                editing,
                onEdit,
                isAdding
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
    val at = view.canvasOf(down.position)
    val node = ChartGeometry.nodeAt(chart, at.x, at.y)
    val reach = EDGE_REACH / view.scale

    val edge = if (node == null) {
        ChartGeometry.edgeAt(chart, at.x, at.y, reach)
    } else {
        null
    }

    val id = node?.id ?: edge?.id

    editing.click(
        down.uptimeMillis,
        DOUBLE_TAP_MILLIS,
        isAdding,
        id
    )

    // A box Shift took out of the choice moves nothing.
    val isMoving = node != null && node.id in editing.chosen

    val moving = chart
        .nodes
        .filter {
            it.id in editing.chosen
        }.takeIf { isMoving }
        .orEmpty()

    drag(down) { moved, delta, position ->
        when {
            moving.isNotEmpty() -> {
                onEdit(
                    ChartEdit.MoveAll(
                        moving.map { moveOf(it, moved, view.scale) }
                    )
                )
            }

            edge == null &&
                node == null &&
                isAdding -> {
                editing.framing = frameOf(down.position, position)
            }

            edge == null && node == null -> {
                editing.pan(delta)
            }
        }
    }

    editing.framing?.let { editing.chooseIn(it, true) }
}

private suspend fun AwaitPointerEventScope.resize(
    down: PointerInputChange,
    node: ChartNode,
    view: ChartView,
    onEdit: (ChartEdit) -> Unit
) = drag(down) { moved, _, _ ->
    val width = node.width + (moved.x / view.scale).roundToInt()
    val height = node.height + (moved.y / view.scale).roundToInt()
    onEdit(ChartEdit.Resize(node.id, width, height))
}

// Follows the pointer that went [down] until it is let go: [onMove] gets how far it moved, the last step and where.
internal suspend fun AwaitPointerEventScope.drag(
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
    minOf(start.x, end.x),
    minOf(start.y, end.y),
    maxOf(start.x, end.x),
    maxOf(start.y, end.y)
)

private fun moveOf(node: ChartNode, moved: Offset, scale: Float): ChartEdit.Move = ChartEdit.Move(
    node.id,
    node.x + (moved.x / scale).roundToInt(),
    node.y + (moved.y / scale).roundToInt()
)

private suspend fun AwaitPointerEventScope.wheel(editing: ChartEditing) {
    val event = awaitPointerEvent()
    if (event.type != PointerEventType.Scroll) return
    val change = event.changes.first()
    val factor = if (change.scrollDelta.y > 0) 1 / ZOOM_STEP else ZOOM_STEP
    editing.zoom(factor, change.position)
    change.consume()
}

@Preview
@Composable
private fun ChartCanvasPreview() {
    val editing = remember {
        ChartEditing({ ChartSamples.ORDERS })
    }

    NotekeaPreviewThemes {
        ChartCanvas(
            ChartSamples.ORDERS,
            editing,
            {},
            {},
            "Orders",
            Modifier.size(600.dp, 400.dp)
        )
    }
}
