package app.notekea.charts.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartShape
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.theme.CanvasColors
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.chart_color
import app.notekea.resources.chart_color_none
import app.notekea.resources.chart_delete
import app.notekea.resources.chart_duplicate
import app.notekea.resources.chart_redo
import app.notekea.resources.chart_shape
import app.notekea.resources.chart_undo
import org.jetbrains.compose.resources.stringResource

private const val SWATCH_DP = 18

/**
 * The bar over a chart: Undo and Redo, and for the boxes chosen ([boxes]) their color, their shape, Duplicate and
 * Delete.
 */
@Composable
internal fun ChartToolbar(
    boxes: Set<String>,
    actions: ChartEditorActions,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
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
            onClick = actions.onUndo
        )

        NotekeaIconButton(
            icon = NotekeaIcons.Redo,
            label = stringResource(resource = Res.string.chart_redo),
            onClick = actions.onRedo
        )

        if (boxes.isEmpty()) return@Row
        Swatches(boxes = boxes, onEdit = actions.onEdit)
        ShapeMenu(boxes = boxes, onEdit = actions.onEdit)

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

// No color, then the six of JSON Canvas.
@Composable
private fun Swatches(boxes: Set<String>, onEdit: (ChartEdit) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val none = stringResource(resource = Res.string.chart_color_none)
    val named = stringResource(resource = Res.string.chart_color)

    val swatches = listOf<Pair<String?, Color>>(null to colors.surface) + CanvasColors.presets

    swatches.forEach { (written, color) ->
        val label = if (written == null) none else "$named $written"

        Box(
            modifier = Modifier
                .size(size = SWATCH_DP.dp)
                .clip(shape = CircleShape)
                .background(color = color)
                .border(
                    width = NotekeaDimensions.BorderWidth,
                    color = colors.outline,
                    shape = CircleShape
                )
                .clickable(role = Role.Button) {
                    onEdit(ChartEdit.Paint(ids = boxes, color = written))
                }
                .semantics { contentDescription = label }
        )
    }
}

@Composable
private fun ShapeMenu(boxes: Set<String>, onEdit: (ChartEdit) -> Unit) {
    val items = ChartShape.entries.map { shape ->
        NotekeaMenuItem(
            label = stringResource(resource = shapeLabelOf(shape = shape)),
            onClick = { onEdit(ChartEdit.Reshape(ids = boxes, shape = shape)) }
        )
    }

    NotekeaMenuButton(
        icon = NotekeaIcons.Shapes,
        label = stringResource(resource = Res.string.chart_shape),
        sections = listOf(items)
    )
}
