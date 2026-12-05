package app.notekea.charts.presentation.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.charts.domain.ChartShape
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
import app.notekea.resources.chart_shape_text
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val BUTTON_DP = 40
private const val SHAPE_DP = 26
private const val FLAT = 0.6f
private const val COLUMNS = 2

private val LABELS: Map<ChartShape, StringResource> = mapOf(
    ChartShape.BOX to Res.string.chart_shape_box,
    ChartShape.ROUNDED to Res.string.chart_shape_rounded,
    ChartShape.DIAMOND to Res.string.chart_shape_diamond,
    ChartShape.ELLIPSE to Res.string.chart_shape_ellipse,
    ChartShape.DATA to Res.string.chart_shape_data,
    ChartShape.DOCUMENT to Res.string.chart_shape_document,
    ChartShape.DATABASE to Res.string.chart_shape_database,
    ChartShape.PREPARATION to Res.string.chart_shape_preparation,
    ChartShape.TEXT to Res.string.chart_shape_text,
    ChartShape.STICKY to Res.string.chart_shape_sticky
)

// Words alone and a sticky note show as their icons: drawn, they look like a box.
private val ICONS: Map<ChartShape, ImageVector> = mapOf(
    ChartShape.TEXT to NotekeaIcons.ChartText,
    ChartShape.STICKY to NotekeaIcons.ChartSticky
)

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

/** The shapes a chart is made of, two to a row, each drawn as it shows: a click adds one ([onShape]). */
@Composable
internal fun ChartPalette(
    onShape: (ChartShape) -> Unit,
    onDrag: (ChartShape, Offset?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(color = MaterialTheme.colorScheme.surfaceContainer)
            .padding(all = NotekeaDimensions.SpacingS),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
    ) {
        ChartShape
            .entries
            .chunked(size = COLUMNS)
            .forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
                    row.forEach { ShapeButton(shape = it, onShape = onShape, onDrag = onDrag) }
                }
            }
    }
}

@Composable
private fun ShapeButton(
    shape: ChartShape,
    onShape: (ChartShape) -> Unit,
    onDrag: (ChartShape, Offset?) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val corner = MaterialTheme.shapes.small
    val label = stringResource(resource = shapeLabelOf(shape = shape))
    val drag = remember { PaletteDrag() }
    val dragging by rememberUpdatedState(newValue = onDrag)

    val button = Modifier
        .size(size = BUTTON_DP.dp)
        .clip(shape = corner)
        .border(
            width = NotekeaDimensions.BorderWidth,
            color = colors.outlineVariant,
            shape = corner
        )
        .clickable(role = Role.Button) { onShape(shape) }
        .draggedOut(
            shape = shape,
            drag = drag,
            onDrag = { dragging }
        )
        .semantics { contentDescription = label }

    val icon = ICONS[shape]

    if (icon != null) {
        Box(modifier = button, contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, tint = colors.primary)
        }

        return
    }

    Canvas(modifier = button) {
        val side = SHAPE_DP.dp.toPx()
        val isFlat = shape != ChartShape.DIAMOND && shape != ChartShape.ELLIPSE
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

        drawPath(path = outline, color = colors.primary, style = Stroke(width = 1.5f))
    }
}

@Preview
@Composable
private fun ChartPalettePreview() {
    NotekeaPreviewThemes { ChartPalette(onShape = {}, onDrag = { _, _ -> }) }
}
