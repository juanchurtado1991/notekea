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
    val box = Rect(topLeft, size)

    return when (shape) {
        ChartShape.BOX, ChartShape.TEXT -> {
            Path().apply { addRect(box) }
        }

        ChartShape.STICKY -> {
            Path().apply {
                addRoundRect(RoundRect(box, CornerRadius(CORNER)))
            }
        }

        ChartShape.ROUNDED -> {
            Path().apply {
                addRoundRect(
                    RoundRect(
                        box,
                        CornerRadius(size.height * HALF)
                    )
                )
            }
        }

        ChartShape.ELLIPSE -> {
            Path().apply { addOval(box) }
        }

        ChartShape.DIAMOND -> {
            diamond(box)
        }

        ChartShape.DATA -> {
            slanted(box)
        }

        ChartShape.PREPARATION -> {
            hexagon(box)
        }

        ChartShape.DOCUMENT -> {
            document(box)
        }

        ChartShape.DATABASE -> {
            database(box)
        }

        ChartShape.SUBPROCESS -> {
            subprocess(box)
        }

        ChartShape.TRIANGLE -> {
            polygon(listOf(box.topCenter, box.bottomRight, box.bottomLeft))
        }
    }
}

private fun polygon(points: List<Offset>): Path = Path().apply {
    moveTo(
        points.first().x,
        points.first().y
    )

    points.drop(n = 1).forEach { lineTo(it.x, it.y) }
    close()
}

private fun diamond(box: Rect): Path = polygon(listOf(box.topCenter, box.centerRight, box.bottomCenter, box.centerLeft))

// Data in or out: a parallelogram leaning right.
private fun slanted(box: Rect): Path {
    val slant = box.height * SLANT

    val topLeft = Offset(
        box.left + slant,
        box.top
    )

    val bottomRight = Offset(
        box.right - slant,
        box.bottom
    )

    return polygon(listOf(topLeft, box.topRight, bottomRight, box.bottomLeft))
}

// A preparation: a box with its sides pointed.
private fun hexagon(box: Rect): Path {
    val inset = box.height * SLANT
    val top = box.top
    val bottom = box.bottom

    return polygon(
        listOf(
            Offset(
                box.left + inset,
                top
            ),
            Offset(
                box.right - inset,
                top
            ),
            box.centerRight,
            Offset(
                box.right - inset,
                bottom
            ),
            Offset(
                box.left + inset,
                bottom
            ),
            box.centerLeft
        )
    )
}

// A document: a box whose bottom edge waves.
private fun document(box: Rect): Path = Path().apply {
    val edge = box.top + box.height * WAVE
    val depth = box.height * WAVE_DEPTH
    moveTo(box.left, box.top)
    lineTo(box.right, box.top)
    lineTo(box.right, edge)
    val quarter = box.width / 4

    cubicTo(
        box.right - quarter,
        edge + depth,
        box.left + quarter,
        edge - depth,
        box.left,
        edge
    )

    close()
}

// A database: a cylinder, its lid drawn whole.
private fun database(box: Rect): Path = Path().apply {
    val lid = box.height * LID

    moveTo(
        box.left,
        box.top + lid
    )

    lineTo(
        box.left,
        box.bottom - lid
    )

    arcTo(
        Rect(box.left, box.bottom - lid * 2, box.right, box.bottom),
        180f,
        -180f,
        false
    )

    lineTo(
        box.right,
        box.top + lid
    )

    addOval(Rect(box.left, box.top, box.right, box.top + lid * 2))
}

// A subprocess (a predefined process): a box with a bar inside each side.
private fun subprocess(box: Rect): Path = Path().apply {
    addRect(box)
    val bar = box.width * BAR

    listOf(box.left + bar, box.right - bar).forEach { x ->
        moveTo(x, box.top)
        lineTo(x, box.bottom)
    }
}
