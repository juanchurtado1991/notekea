package app.notekea.charts.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.charts.domain.ChartShape
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.CanvasColors
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.chart_color_1
import app.notekea.resources.chart_color_2
import app.notekea.resources.chart_color_3
import app.notekea.resources.chart_color_4
import app.notekea.resources.chart_color_5
import app.notekea.resources.chart_color_6
import app.notekea.resources.chart_color_none
import app.notekea.resources.chart_delete
import app.notekea.resources.chart_duplicate
import app.notekea.resources.chart_redo
import app.notekea.resources.chart_shape
import app.notekea.resources.chart_undo
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val SWATCH_DP = 18
private const val CHOSEN_BORDER_DP = 2

/**
 * The bar over a chart: Undo and Redo, and when boxes are chosen ([isChoosing]) their color (the one they all have,
 * [painted], shows chosen), their shape, Duplicate and Delete.
 */
@Composable
internal fun ChartToolbar(
    isChoosing: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onPaint: (String?) -> Unit,
    onReshape: (ChartShape) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    painted: String?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = NotekeaDimensions.SpacingS),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotekeaIconButton(
            icon = NotekeaIcons.Undo,
            label = stringResource(resource = Res.string.chart_undo),
            onClick = onUndo
        )

        NotekeaIconButton(
            icon = NotekeaIcons.Redo,
            label = stringResource(resource = Res.string.chart_redo),
            onClick = onRedo
        )

        if (!isChoosing) return@Row
        Swatches(painted = painted, onPaint = onPaint)
        ShapeMenu(onReshape = onReshape)

        NotekeaIconButton(
            icon = NotekeaIcons.Duplicate,
            label = stringResource(resource = Res.string.chart_duplicate),
            onClick = onDuplicate
        )

        NotekeaIconButton(
            icon = NotekeaIcons.Delete,
            label = stringResource(resource = Res.string.chart_delete),
            onClick = onDelete
        )
    }
}

// No color, then the six of JSON Canvas, each named and the boxes' own shown chosen.
@Composable
private fun Swatches(painted: String?, onPaint: (String?) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val swatches = listOf<Pair<String?, Color>>(null to colors.surface) + CanvasColors.presets

    swatches.forEach { (written, color) ->
        val label = stringResource(resource = colorLabelOf(written = written))
        val isChosen = written == painted
        val ring = if (isChosen) colors.tertiary else colors.outline
        val width = if (isChosen) CHOSEN_BORDER_DP.dp else NotekeaDimensions.BorderWidth

        Box(
            modifier = Modifier
                .size(size = SWATCH_DP.dp)
                .clip(shape = CircleShape)
                .background(color = color)
                .border(width = width, color = ring, shape = CircleShape)
                .selectable(selected = isChosen, role = Role.RadioButton) { onPaint(written) }
                .semantics { contentDescription = label }
        )
    }
}

private fun colorLabelOf(written: String?): StringResource = when (written) {
    "1" -> Res.string.chart_color_1
    "2" -> Res.string.chart_color_2
    "3" -> Res.string.chart_color_3
    "4" -> Res.string.chart_color_4
    "5" -> Res.string.chart_color_5
    "6" -> Res.string.chart_color_6
    else -> Res.string.chart_color_none
}

@Composable
private fun ShapeMenu(onReshape: (ChartShape) -> Unit) {
    val items = ChartShape.entries.map { shape ->
        NotekeaMenuItem(
            label = stringResource(resource = shapeLabelOf(shape = shape)),
            onClick = { onReshape(shape) }
        )
    }

    NotekeaMenuButton(
        icon = NotekeaIcons.Shapes,
        label = stringResource(resource = Res.string.chart_shape),
        sections = listOf(items)
    )
}

@Preview
@Composable
private fun ChartToolbarPreview() {
    NotekeaPreviewThemes {
        ChartToolbar(
            isChoosing = true,
            onUndo = {},
            onRedo = {},
            onPaint = {},
            onReshape = {},
            onDuplicate = {},
            onDelete = {},
            painted = "4"
        )
    }
}
