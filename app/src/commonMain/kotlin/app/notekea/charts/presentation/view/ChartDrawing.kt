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
import app.notekea.core.presentation.designsystem.theme.CanvasColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Room between a box's edge and its words, a canvas unit a dp: drawn, and while they are written. */
internal const val WORDS_PADDING = 10f
private const val ARROW_HEAD = 10f
private const val ARROW_ANGLE = 0.45f
private const val CORNER = 8f
private const val STROKE = 1.5f
private const val CHOSEN_STROKE = 3f
private const val TINT = 0.22f
private const val GROUP_TINT = 0.08f

/**
 * A chart drawn through [view]: groups behind, then arrows, then boxes with their words; [chosen] in the accent. The
 * box or arrow [writing] is in has no words drawn: its field shows them.
 */
internal fun DrawScope.drawChart(
    chart: Chart,
    view: ChartView,
    paint: ChartPaint,
    measurer: TextMeasurer,
    chosen: Set<String> = emptySet(),
    writing: String? = null
) {
    val (groups, boxes) = chart.nodes.partition { it.kind == ChartNodeKind.GROUP }
    groups.forEach { drawGroup(node = it, view = view, paint = paint, measurer = measurer) }

    chart.edges.forEach { edge ->
        val ends = ChartGeometry.endsOf(chart = chart, edge = edge) ?: return@forEach
        val shown = if (edge.id == writing) edge.copy(label = "") else edge

        drawEdge(
            edge = shown,
            ends = ends,
            view = view,
            paint = paint,
            measurer = measurer,
            isChosen = edge.id in chosen
        )
    }

    boxes.forEach {
        val shown = if (it.id == writing) it.copy(text = "") else it

        drawBox(
            node = shown,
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

    drawOutline(node = node, topLeft = topLeft, size = size, paint = paint, isChosen = isChosen)

    drawWords(
        text = node.text,
        topLeft = topLeft,
        size = size,
        view = view,
        paint = paint,
        measurer = measurer
    )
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

    // Its colour, as Obsidian shows it, lighter than its boxes'.
    val tint = CanvasColors.of(written = node.color)?.copy(alpha = GROUP_TINT)

    drawRoundRect(
        color = tint ?: paint.group,
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(CORNER, CORNER)
    )

    if (node.text.isEmpty()) return

    val label = measurer.measure(
        text = node.text,
        style = paint.textStyle.copy(
            color = paint.text,
            fontSize = paint.textStyle.fontSize * (view.scale / density)
        )
    )

    drawText(
        textLayoutResult = label,
        topLeft = Offset(
            x = topLeft.x + WORDS_PADDING * view.scale,
            y = topLeft.y + WORDS_PADDING * view.scale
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
            fontSize = paint.textStyle.fontSize * (view.scale / density)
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

// A box's words, centred and wrapped to its width, cut with an ellipsis when they do not fit its height; their size
// follows the zoom, a canvas unit a dp.
private fun DrawScope.drawWords(
    text: String,
    topLeft: Offset,
    size: Size,
    view: ChartView,
    paint: ChartPaint,
    measurer: TextMeasurer
) {
    if (text.isEmpty()) return
    val padding = WORDS_PADDING * view.scale
    val width = (size.width - padding * 2).toInt().coerceAtLeast(minimumValue = 1)
    val height = (size.height - padding).toInt().coerceAtLeast(minimumValue = 1)

    val style = paint.textStyle.copy(
        color = paint.text,
        textAlign = TextAlign.Center,
        fontSize = paint.textStyle.fontSize * (view.scale / density)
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

// A box's shape: filled with its color's tint, or the sticky note's; words alone have none unless chosen.
private fun DrawScope.drawOutline(
    node: ChartNode,
    topLeft: Offset,
    size: Size,
    paint: ChartPaint,
    isChosen: Boolean
) {
    val color = CanvasColors.of(written = node.color)
    val outline = outlineOf(shape = node.shape, topLeft = topLeft, size = size)
    val isBare = node.shape == ChartShape.TEXT

    val fill = when {
        node.shape == ChartShape.STICKY -> color?.copy(alpha = TINT) ?: paint.sticky
        color != null -> color.copy(alpha = TINT)
        else -> paint.box
    }

    if (!isBare) drawPath(path = outline, color = paint.box)
    if (!isBare) drawPath(path = outline, color = fill)
    val border = if (isChosen) paint.chosen else color ?: paint.border
    val isBordered = isChosen || (!isBare && node.shape != ChartShape.STICKY)
    val stroke = Stroke(width = if (isChosen) CHOSEN_STROKE else STROKE)
    if (isBordered) drawPath(path = outline, color = border, style = stroke)
}
