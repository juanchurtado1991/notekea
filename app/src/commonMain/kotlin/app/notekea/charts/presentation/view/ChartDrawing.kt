package app.notekea.charts.presentation.view

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdge
import app.notekea.charts.domain.ChartGeometry
import app.notekea.charts.domain.ChartNode
import app.notekea.charts.domain.ChartNodeKind
import app.notekea.charts.domain.ChartShape
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private const val ARROW_HEAD = 10f
private const val ARROW_ANGLE = 0.45f
private const val CORNER = 8f
private const val TEXT_PADDING = 10f
private const val STROKE = 1.5f
private const val CHOSEN_STROKE = 3f

/** A chart drawn through [view]: groups behind, then arrows, then boxes with their words; [chosen] in the accent. */
internal fun DrawScope.drawChart(
    chart: Chart,
    view: ChartView,
    paint: ChartPaint,
    measurer: TextMeasurer,
    chosen: Set<String> = emptySet()
) {
    val (groups, boxes) = chart.nodes.partition { it.kind == ChartNodeKind.GROUP }
    groups.forEach { drawGroup(node = it, view = view, paint = paint, measurer = measurer) }

    chart.edges.forEach { edge ->
        val ends = ChartGeometry.endsOf(chart = chart, edge = edge) ?: return@forEach

        drawEdge(
            edge = edge,
            ends = ends,
            view = view,
            paint = paint,
            measurer = measurer,
            isChosen = edge.id in chosen
        )
    }

    boxes.forEach {
        drawBox(
            node = it,
            view = view,
            paint = paint,
            measurer = measurer,
            isChosen = it.id in chosen
        )
    }
}

private fun DrawScope.drawBox(
    node: ChartNode,
    view: ChartView,
    paint: ChartPaint,
    measurer: TextMeasurer,
    isChosen: Boolean
) {
    val topLeft = view.screenOf(
        x = node.x.toFloat(),
        y = node.y.toFloat()
    )

    val size = Size(
        width = node.width * view.scale,
        height = node.height * view.scale
    )

    val border = if (isChosen) paint.chosen else paint.border
    val stroke = Stroke(width = if (isChosen) CHOSEN_STROKE else STROKE)
    val outline = outlineOf(shape = node.shape, topLeft = topLeft, size = size, scale = view.scale)
    drawPath(path = outline, color = paint.box)
    drawPath(path = outline, color = border, style = stroke)

    drawWords(
        text = node.text,
        topLeft = topLeft,
        size = size,
        view = view,
        paint = paint,
        measurer = measurer
    )
}

internal fun outlineOf(
    shape: ChartShape,
    topLeft: Offset,
    size: Size,
    scale: Float
): Path = Path().apply {
    when (shape) {
        ChartShape.BOX -> {
            addRect(
                rect = androidx.compose.ui.geometry.Rect(offset = topLeft, size = size)
            )
        }

        ChartShape.ROUNDED -> {
            addRoundRect(
                roundRect = androidx.compose.ui.geometry.RoundRect(
                    rect = androidx.compose.ui.geometry.Rect(offset = topLeft, size = size),
                    cornerRadius = CornerRadius(
                        x = size.height / 2,
                        y = size.height / 2
                    )
                )
            )
        }

        ChartShape.DIAMOND -> {
            moveTo(
                x = topLeft.x + size.width / 2,
                y = topLeft.y
            )

            lineTo(
                x = topLeft.x + size.width,
                y = topLeft.y + size.height / 2
            )

            lineTo(
                x = topLeft.x + size.width / 2,
                y = topLeft.y + size.height
            )

            lineTo(
                x = topLeft.x,
                y = topLeft.y + size.height / 2
            )

            close()
        }

        ChartShape.ELLIPSE -> {
            addOval(
                oval = androidx.compose.ui.geometry.Rect(offset = topLeft, size = size)
            )
        }
    }
}

private fun DrawScope.drawGroup(
    node: ChartNode,
    view: ChartView,
    paint: ChartPaint,
    measurer: TextMeasurer
) {
    val topLeft = view.screenOf(
        x = node.x.toFloat(),
        y = node.y.toFloat()
    )

    val size = Size(
        width = node.width * view.scale,
        height = node.height * view.scale
    )

    drawRoundRect(
        color = paint.group,
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(CORNER, CORNER)
    )

    if (node.text.isEmpty()) return

    val label = measurer.measure(
        text = node.text,
        style = paint.textStyle.copy(color = paint.text)
    )

    drawText(
        textLayoutResult = label,
        topLeft = Offset(
            x = topLeft.x + TEXT_PADDING,
            y = topLeft.y + TEXT_PADDING
        )
    )
}

private fun DrawScope.drawEdge(
    edge: ChartEdge,
    ends: ChartGeometry.Ends,
    view: ChartView,
    paint: ChartPaint,
    measurer: TextMeasurer,
    isChosen: Boolean
) {
    val start = view.screenOf(x = ends.start.x, y = ends.start.y)
    val end = view.screenOf(x = ends.end.x, y = ends.end.y)
    val color = if (isChosen) paint.chosen else paint.line

    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = if (isChosen) CHOSEN_STROKE else STROKE
    )

    val angle = atan2(
        y = end.y - start.y,
        x = end.x - start.x
    )

    val head = Path().apply {
        moveTo(x = end.x, y = end.y)

        lineTo(
            x = end.x - ARROW_HEAD * cos(angle - ARROW_ANGLE),
            y = end.y - ARROW_HEAD * sin(angle - ARROW_ANGLE)
        )

        lineTo(
            x = end.x - ARROW_HEAD * cos(angle + ARROW_ANGLE),
            y = end.y - ARROW_HEAD * sin(angle + ARROW_ANGLE)
        )

        close()
    }

    drawPath(path = head, color = color)
    if (edge.label.isEmpty()) return

    val label = measurer.measure(
        text = edge.label,
        style = paint.textStyle.copy(
            color = paint.text,
            fontSize = paint.textStyle.fontSize * view.scale
        )
    )

    val middle = Offset(
        x = (start.x + end.x) / 2,
        y = (start.y + end.y) / 2
    )

    val topLeft = Offset(
        x = middle.x - label.size.width / 2f,
        y = middle.y - label.size.height / 2f
    )

    drawRect(
        color = paint.box,
        topLeft = topLeft,
        size = Size(
            label.size.width.toFloat(),
            label.size.height.toFloat()
        )
    )

    drawText(textLayoutResult = label, topLeft = topLeft)
}

// A box's words, centred and wrapped to its width, cut with an ellipsis when they do not fit its height.
private fun DrawScope.drawWords(
    text: String,
    topLeft: Offset,
    size: Size,
    view: ChartView,
    paint: ChartPaint,
    measurer: TextMeasurer
) {
    if (text.isEmpty()) return
    val padding = TEXT_PADDING * view.scale
    val width = (size.width - padding * 2).toInt().coerceAtLeast(minimumValue = 1)
    val height = (size.height - padding).toInt().coerceAtLeast(minimumValue = 1)

    val style = paint.textStyle.copy(
        color = paint.text,
        textAlign = TextAlign.Center,
        fontSize = paint.textStyle.fontSize * view.scale
    )

    val words = measurer.measure(
        text = text,
        style = style,
        overflow = TextOverflow.Ellipsis,
        constraints = Constraints(maxWidth = width, maxHeight = height)
    )

    val left = topLeft.x + (size.width - words.size.width) / 2
    val top = topLeft.y + (size.height - words.size.height) / 2

    drawText(
        textLayoutResult = words,
        topLeft = Offset(x = left, y = top)
    )
}
