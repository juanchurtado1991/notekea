package app.notekea.charts.presentation.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.notekea.charts.domain.ChartShape
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.chart_shape_box
import app.notekea.resources.chart_shape_diamond
import app.notekea.resources.chart_shape_ellipse
import app.notekea.resources.chart_shape_rounded
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val BUTTON_DP = 44
private const val SHAPE_DP = 28

private val LABELS: Map<ChartShape, StringResource> = mapOf(
    ChartShape.BOX to Res.string.chart_shape_box,
    ChartShape.ROUNDED to Res.string.chart_shape_rounded,
    ChartShape.DIAMOND to Res.string.chart_shape_diamond,
    ChartShape.ELLIPSE to Res.string.chart_shape_ellipse
)

/** The shapes a chart is made of, each drawn as it shows: a click adds one ([onShape]). */
@Composable
internal fun ChartPalette(onShape: (ChartShape) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier.padding(all = NotekeaDimensions.SpacingS),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        ChartShape.entries.forEach { shape ->
            val label = stringResource(resource = LABELS.getValue(shape))
            val corner = MaterialTheme.shapes.small

            Canvas(
                modifier = Modifier
                    .size(size = BUTTON_DP.dp)
                    .clip(shape = corner)
                    .border(
                        width = NotekeaDimensions.BorderWidth,
                        color = colors.outlineVariant,
                        shape = corner
                    )
                    .clickable(role = Role.Button) { onShape(shape) }
                    .semantics { contentDescription = label }
            ) {
                val side = SHAPE_DP.dp.toPx()

                val isWide = shape == ChartShape.BOX || shape == ChartShape.ROUNDED

                val height = if (isWide) {
                    side * 0.6f
                } else {
                    side
                }

                val topLeft = androidx
                    .compose
                    .ui
                    .geometry
                    .Offset((size.width - side) / 2, (size.height - height) / 2)

                val outline = outlineOf(
                    shape = shape,
                    topLeft = topLeft,
                    size = Size(side, height),
                    scale = 1f
                )

                drawPath(path = outline, color = colors.primary, style = Stroke(width = 1.5f))
            }
        }
    }
}
