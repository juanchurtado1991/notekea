package app.notekea.charts.presentation.view

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import app.notekea.charts.domain.ChartShape

private const val SLANT = 0.25f
private const val WAVE = 0.85f
private const val WAVE_DEPTH = 0.2f
private const val LID = 0.14f
private const val CORNER = 6f
private const val HALF = 0.5f
private const val BAR = 0.1f

/** The outline of a box of [shape] at [topLeft], [size] on screen, as flowcharts draw it. */
internal fun outlineOf(shape: ChartShape, topLeft: Offset, size: Size): Path {
    val box = Rect(offset = topLeft, size = size)

    return when (shape) {
        ChartShape.BOX, ChartShape.TEXT -> {
            Path().apply { addRect(rect = box) }
        }

        ChartShape.STICKY -> {
            Path().apply {
                addRoundRect(roundRect = RoundRect(rect = box, cornerRadius = CornerRadius(CORNER)))
            }
        }

        ChartShape.ROUNDED -> {
            Path().apply {
                addRoundRect(
                    roundRect = RoundRect(
                        rect = box,
                        cornerRadius = CornerRadius(size.height * HALF)
                    )
                )
            }
        }

        ChartShape.ELLIPSE -> {
            Path().apply { addOval(oval = box) }
        }

        ChartShape.DIAMOND -> {
            diamond(box = box)
        }

        ChartShape.DATA -> {
            slanted(box = box)
        }

        ChartShape.PREPARATION -> {
            hexagon(box = box)
        }

        ChartShape.DOCUMENT -> {
            document(box = box)
        }

        ChartShape.DATABASE -> {
            database(box = box)
        }

        ChartShape.SUBPROCESS -> {
            subprocess(box = box)
        }

        ChartShape.TRIANGLE -> {
            polygon(points = listOf(box.topCenter, box.bottomRight, box.bottomLeft))
        }
    }
}

private fun polygon(points: List<Offset>): Path = Path().apply {
    moveTo(
        x = points.first().x,
        y = points.first().y
    )

    points.drop(n = 1).forEach { lineTo(x = it.x, y = it.y) }
    close()
}

private fun diamond(box: Rect): Path =
    polygon(points = listOf(box.topCenter, box.centerRight, box.bottomCenter, box.centerLeft))

// Data in or out: a parallelogram leaning right.
private fun slanted(box: Rect): Path {
    val slant = box.height * SLANT

    val topLeft = Offset(
        x = box.left + slant,
        y = box.top
    )

    val bottomRight = Offset(
        x = box.right - slant,
        y = box.bottom
    )

    return polygon(points = listOf(topLeft, box.topRight, bottomRight, box.bottomLeft))
}

// A preparation: a box with its sides pointed.
private fun hexagon(box: Rect): Path {
    val inset = box.height * SLANT
    val top = box.top
    val bottom = box.bottom

    return polygon(
        points = listOf(
            Offset(
                x = box.left + inset,
                y = top
            ),
            Offset(
                x = box.right - inset,
                y = top
            ),
            box.centerRight,
            Offset(
                x = box.right - inset,
                y = bottom
            ),
            Offset(
                x = box.left + inset,
                y = bottom
            ),
            box.centerLeft
        )
    )
}

// A document: a box whose bottom edge waves.
private fun document(box: Rect): Path = Path().apply {
    val edge = box.top + box.height * WAVE
    val depth = box.height * WAVE_DEPTH
    moveTo(x = box.left, y = box.top)
    lineTo(x = box.right, y = box.top)
    lineTo(x = box.right, y = edge)
    val quarter = box.width / 4

    cubicTo(
        x1 = box.right - quarter,
        y1 = edge + depth,
        x2 = box.left + quarter,
        y2 = edge - depth,
        x3 = box.left,
        y3 = edge
    )

    close()
}

// A database: a cylinder, its lid drawn whole.
private fun database(box: Rect): Path = Path().apply {
    val lid = box.height * LID

    moveTo(
        x = box.left,
        y = box.top + lid
    )

    lineTo(
        x = box.left,
        y = box.bottom - lid
    )

    arcTo(
        rect = Rect(box.left, box.bottom - lid * 2, box.right, box.bottom),
        startAngleDegrees = 180f,
        sweepAngleDegrees = -180f,
        forceMoveTo = false
    )

    lineTo(
        x = box.right,
        y = box.top + lid
    )

    addOval(oval = Rect(box.left, box.top, box.right, box.top + lid * 2))
}

// A subprocess (a predefined process): a box with a bar inside each side.
private fun subprocess(box: Rect): Path = Path().apply {
    addRect(rect = box)
    val bar = box.width * BAR

    listOf(box.left + bar, box.right - bar).forEach { x ->
        moveTo(x = x, y = box.top)
        lineTo(x = x, y = box.bottom)
    }
}
