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
    groups.forEach { drawGroup(it, view, paint, measurer) }

    chart.edges.forEach { edge ->
        val ends = ChartGeometry.endsOf(chart, edge) ?: return@forEach
        val shown = if (edge.id == writing) edge.copy(label = "") else edge

        drawEdge(
            shown,
            ends,
            view,
            paint,
            measurer,
            edge.id in chosen
        )
    }

    boxes.forEach {
        val shown = if (it.id == writing) it.copy(text = "") else it

        drawBox(
            shown,
            view,
            paint,
            measurer,
            it.id in chosen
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
        node.x.toFloat(),
        node.y.toFloat()
    )

    val size = Size(
        node.width * view.scale,
        node.height * view.scale
    )

    drawOutline(node, topLeft, size, paint, isChosen)

    drawWords(
        node.text,
        topLeft,
        size,
        view,
        paint,
        measurer
    )
}

private fun DrawScope.drawGroup(
    node: ChartNode,
    view: ChartView,
    paint: ChartPaint,
    measurer: TextMeasurer
) {
    val topLeft = view.screenOf(
        node.x.toFloat(),
        node.y.toFloat()
    )

    val size = Size(
        node.width * view.scale,
        node.height * view.scale
    )

    // Its colour, as Obsidian shows it, lighter than its boxes'.
    val tint = CanvasColors.of(node.color)?.copy(alpha = GROUP_TINT)

    drawRoundRect(
        tint ?: paint.group,
        topLeft,
        size,
        CornerRadius(CORNER, CORNER)
    )

    if (node.text.isEmpty()) return

    val label = measurer.measure(
        node.text,
        paint.textStyle.copy(
            paint.text,
            paint.textStyle.fontSize * (view.scale / density)
        )
    )

    drawText(
        label,
        topLeft = Offset(
            topLeft.x + WORDS_PADDING * view.scale,
            topLeft.y + WORDS_PADDING * view.scale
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
    val start = view.screenOf(ends.start.x, ends.start.y)
    val end = view.screenOf(ends.end.x, ends.end.y)
    val color = if (isChosen) paint.chosen else paint.line

    drawLine(
        color,
        start,
        end,
        if (isChosen) CHOSEN_STROKE else STROKE
    )

    val angle = atan2(
        end.y - start.y,
        end.x - start.x
    )

    val head = Path().apply {
        moveTo(end.x, end.y)

        lineTo(
            end.x - ARROW_HEAD * cos(angle - ARROW_ANGLE),
            end.y - ARROW_HEAD * sin(angle - ARROW_ANGLE)
        )

        lineTo(
            end.x - ARROW_HEAD * cos(angle + ARROW_ANGLE),
            end.y - ARROW_HEAD * sin(angle + ARROW_ANGLE)
        )

        close()
    }

    drawPath(head, color)
    if (edge.label.isEmpty()) return

    val label = measurer.measure(
        edge.label,
        paint.textStyle.copy(
            paint.text,
            paint.textStyle.fontSize * (view.scale / density)
        )
    )

    val middle = Offset(
        (start.x + end.x) / 2,
        (start.y + end.y) / 2
    )

    val topLeft = Offset(
        middle.x - label.size.width / 2f,
        middle.y - label.size.height / 2f
    )

    drawRect(
        paint.box,
        topLeft,
        Size(
            label.size.width.toFloat(),
            label.size.height.toFloat()
        )
    )

    drawText(label, topLeft = topLeft)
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
    val width = (size.width - padding * 2).toInt().coerceAtLeast(1)
    val height = (size.height - padding).toInt().coerceAtLeast(1)

    val style = paint.textStyle.copy(
        paint.text,
        textAlign = TextAlign.Center,
        fontSize = paint.textStyle.fontSize * (view.scale / density)
    )

    val words = measurer.measure(
        text,
        style,
        TextOverflow.Ellipsis,
        constraints = Constraints(maxWidth = width, maxHeight = height)
    )

    val left = topLeft.x + (size.width - words.size.width) / 2
    val top = topLeft.y + (size.height - words.size.height) / 2

    drawText(
        words,
        topLeft = Offset(left, top)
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
    val color = CanvasColors.of(node.color)
    val outline = outlineOf(node.shape, topLeft, size)
    val isBare = node.shape == ChartShape.TEXT

    val fill = when {
        node.shape == ChartShape.STICKY -> color?.copy(TINT) ?: paint.sticky
        color != null -> color.copy(TINT)
        else -> paint.box
    }

    if (!isBare) drawPath(outline, paint.box)
    if (!isBare) drawPath(outline, fill)
    val border = if (isChosen) paint.chosen else color ?: paint.border
    val isBordered = isChosen || (!isBare && node.shape != ChartShape.STICKY)
    val stroke = Stroke(if (isChosen) CHOSEN_STROKE else STROKE)
    if (isBordered) drawPath(outline, border, style = stroke)
}
