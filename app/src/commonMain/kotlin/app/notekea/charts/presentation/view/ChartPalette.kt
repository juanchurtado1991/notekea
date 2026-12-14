package app.notekea.charts.presentation.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.charts.domain.ChartShape
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaTooltip
import app.notekea.core.presentation.designsystem.components.layout.NotekeaFloatingBar
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.chart_shape_box
import app.notekea.resources.chart_shape_data
import app.notekea.resources.chart_shape_database
import app.notekea.resources.chart_shape_diamond
import app.notekea.resources.chart_shape_document
import app.notekea.resources.chart_shape_ellipse
import app.notekea.resources.chart_shape_preparation
import app.notekea.resources.chart_shape_rounded
import app.notekea.resources.chart_shape_sticky
import app.notekea.resources.chart_shape_subprocess
import app.notekea.resources.chart_shape_triangle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val SHAPE_DP = 20
private const val FLAT = 0.6f

private val LABELS: Map<ChartShape, StringResource> = mapOf(
    ChartShape.BOX to Res.string.chart_shape_box,
    ChartShape.ROUNDED to Res.string.chart_shape_rounded,
    ChartShape.DIAMOND to Res.string.chart_shape_diamond,
    ChartShape.ELLIPSE to Res.string.chart_shape_ellipse,
    ChartShape.DATA to Res.string.chart_shape_data,
    ChartShape.DOCUMENT to Res.string.chart_shape_document,
    ChartShape.DATABASE to Res.string.chart_shape_database,
    ChartShape.PREPARATION to Res.string.chart_shape_preparation,
    ChartShape.SUBPROCESS to Res.string.chart_shape_subprocess,
    ChartShape.TRIANGLE to Res.string.chart_shape_triangle,
    ChartShape.STICKY to Res.string.chart_shape_sticky
)

// The shapes drawn as tall as wide in the palette; the others are flatter, as boxes are.
private val SQUARE = setOf(ChartShape.DIAMOND, ChartShape.ELLIPSE, ChartShape.TRIANGLE)

// The palette's groups: the basic shapes, the flowchart's, and the sticky note.
private val SHAPE_GROUPS: List<List<ChartShape>> = listOf(
    listOf(
        ChartShape.BOX,
        ChartShape.ROUNDED,
        ChartShape.ELLIPSE,
        ChartShape.DIAMOND,
        ChartShape.TRIANGLE
    ),
    listOf(
        ChartShape.DATA,
        ChartShape.DOCUMENT,
        ChartShape.DATABASE,
        ChartShape.PREPARATION,
        ChartShape.SUBPROCESS
    ),
    listOf(ChartShape.STICKY)
)

// A sticky note shows as its icon: drawn, it looks like a box.
private val ICONS: Map<ChartShape, ImageVector> = mapOf(
    ChartShape.STICKY to NotekeaIcons.ChartSticky
)

/**
 * The shapes a box can be given, in the palette and the shape menu: words alone are not one, since any shape is written
 * in with a double click; a file another app wrote with them still shows them.
 */
internal val placedShapes: List<ChartShape> = ChartShape.entries - ChartShape.TEXT

/** What [shape] is called, in the palette and the shape menu. */
internal fun shapeLabelOf(shape: ChartShape): StringResource = LABELS.getValue(shape)

// A shape dragged out of the palette: where the pointer is in the window, then null where it was let go.
private fun Modifier.draggedOut(
    shape: ChartShape,
    drag: PaletteDrag,
    onDrag: () -> (ChartShape, Offset?) -> Unit
): Modifier = onGloballyPositioned { drag.origin = it.positionInRoot() }
    .pointerInput(shape) {
        fun moved(change: PointerInputChange, amount: Offset) {
            change.consume()
            drag.at += amount
            onDrag()(shape, drag.at)
        }

        detectDragGestures(
            onDragStart = { drag.at = drag.origin + it },
            onDrag = { change, amount -> moved(change = change, amount = amount) },
            onDragEnd = { onDrag()(shape, null) },
            onDragCancel = { onDrag()(shape, null) }
        )
    }

/**
 * The shapes a chart is made of, on a rail floating over the canvas in three groups (the basic shapes, the flowchart's,
 * the sticky note), each drawn as it shows and named on hover: a click adds one ([onShape]), a drag places it.
 */
@Composable
internal fun ChartPalette(
    onShape: (ChartShape) -> Unit,
    onDrag: (ChartShape, Offset?) -> Unit,
    modifier: Modifier = Modifier
) {
    NotekeaFloatingBar(
        groups = SHAPE_GROUPS.map { group ->
            {
                group.forEach { ShapeButton(shape = it, onShape = onShape, onDrag = onDrag) }
            }
        },
        modifier = modifier,
        isVertical = true
    )
}

@Composable
private fun ShapeButton(
    shape: ChartShape,
    onShape: (ChartShape) -> Unit,
    onDrag: (ChartShape, Offset?) -> Unit
) {
    val corner = MaterialTheme.shapes.small
    val label = stringResource(resource = shapeLabelOf(shape = shape))
    val drag = remember { PaletteDrag() }
    val dragging by rememberUpdatedState(newValue = onDrag)

    val button = Modifier
        .size(size = NotekeaDimensions.ControlHeight)
        .clip(shape = corner)
        .clickable(role = Role.Button) { onShape(shape) }
        .pointerHoverIcon(icon = PointerIcon.Hand)
        .draggedOut(
            shape = shape,
            drag = drag,
            onDrag = { dragging }
        )
        .semantics { contentDescription = label }

    NotekeaTooltip(label = label, isBeside = true) { ShapeGlyph(shape = shape, modifier = button) }
}

// The shape drawn as it shows on the chart, or its icon.
@Composable
private fun ShapeGlyph(shape: ChartShape, modifier: Modifier) {
    val color = MaterialTheme.colorScheme.onSurface
    val icon = ICONS[shape]

    if (icon != null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, tint = color)
        }

        return
    }

    Canvas(modifier = modifier) {
        val side = SHAPE_DP.dp.toPx()
        val isFlat = shape !in SQUARE
        val height = if (isFlat) side * FLAT else side

        val topLeft = Offset(
            x = (size.width - side) / 2,
            y = (size.height - height) / 2
        )

        val outline = outlineOf(
            shape = shape,
            topLeft = topLeft,
            size = Size(width = side, height = height)
        )

        drawPath(path = outline, color = color, style = Stroke(width = 1.5f))
    }
}

@Preview
@Composable
private fun ChartPalettePreview() {
    NotekeaPreviewThemes { ChartPalette(onShape = {}, onDrag = { _, _ -> }) }
}
