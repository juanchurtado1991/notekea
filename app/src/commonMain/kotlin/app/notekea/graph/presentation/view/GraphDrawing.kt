package app.notekea.graph.presentation.view

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import app.notekea.core.notes.domain.RelativePath
import app.notekea.graph.presentation.model.GraphDot
import app.notekea.graph.presentation.model.GraphLine

private const val DIMMED = 0.18f
private const val DEPTH_FADE = 0.2f
private const val HALO_GROWTH = 8f
private const val HALO_ALPHA = 0.22f
private const val LABEL_GAP = 6f
private const val LABEL_WIDTH = 150
private const val LABEL_PADDING = 3f
private const val LINK_WIDTH = 1.4f
private const val RELATED_WIDTH = 1.2f
private val RELATED_DASH = floatArrayOf(4f, 6f)

internal fun DrawScope.drawLines(lines: List<GraphLine>, paint: GraphPaint) {
    lines.forEach { line ->
        val start = paint.places[line.first]
        val end = paint.places[line.second]

        if (start != null && end != null) {
            val isDimmed = paint.isDimmed(line.first) || paint.isDimmed(line.second)

            val dash = if (line.isRelated) {
                PathEffect.dashPathEffect(
                    RELATED_DASH
                )
            } else {
                null
            }

            val color = (if (line.isRelated) paint.accent else paint.lineColor).copy(
                if (isDimmed) DIMMED else 1f
            )

            drawLine(
                color,
                start,
                end,
                if (line.isRelated) RELATED_WIDTH else LINK_WIDTH,
                pathEffect = dash
            )
        }
    }
}

internal fun DrawScope.drawDots(
    dots: List<GraphDot>,
    paint: GraphPaint,
    measurer: TextMeasurer,
    fade: Float
) {
    dots.forEach { dot ->
        val center = paint.places[dot.path] ?: return@forEach
        val radius = dot.radius * paint.scale

        val alpha = fade * if (paint.isDimmed(dot.path)) DIMMED else 1f - dot.depth * DEPTH_FADE / 2

        if (dot.path == paint.selected) {
            drawCircle(
                paint.accent.copy(HALO_ALPHA),
                radius + HALO_GROWTH,
                center
            )
        }

        drawCircle(
            paint.colorOf(dot).copy(alpha),
            radius,
            center
        )

        val isNamed = fade == 1f && (
            paint.showsAllLabels ||
                dot.path == paint.selected ||
                dot.path in paint.hovered ||
                paint.isNamedMatch(dot.path)
        )

        if (isNamed) drawName(dot, center, radius, alpha, paint, measurer)
    }
}

private fun DrawScope.drawName(
    dot: GraphDot,
    center: Offset,
    radius: Float,
    alpha: Float,
    paint: GraphPaint,
    measurer: TextMeasurer
) {
    val text = measurer.measure(
        dot.name,
        paint.labelStyle,
        TextOverflow.Ellipsis,
        maxLines = 1,
        constraints = Constraints(maxWidth = LABEL_WIDTH)
    )

    val topLeft = Offset(
        center.x - text.size.width / 2f,
        center.y + radius + LABEL_GAP
    )

    drawRoundRect(
        paint.labelBackground.copy(paint.labelBackground.alpha * alpha),
        topLeft - Offset(
            LABEL_PADDING,
            LABEL_PADDING / 2
        ),
        Size(
            text.size.width + LABEL_PADDING * 2,
            text.size.height + LABEL_PADDING
        ),
        CornerRadius(LABEL_PADDING, LABEL_PADDING)
    )

    drawText(text, topLeft = topLeft, alpha = alpha)
}
