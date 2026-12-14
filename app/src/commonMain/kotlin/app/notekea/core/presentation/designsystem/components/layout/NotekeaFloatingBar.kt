package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

private const val SHADOW_DP = 6
private const val PREVIEW_UNDO = "Undo"
private const val PREVIEW_REDO = "Redo"
private const val PREVIEW_DELETE = "Delete"

/**
 * A bar of tools floating over a canvas, raised on a shadow: [groups] of related tools separated by thin lines, in a
 * column when [isVertical], else in a row.
 */
@Composable
fun NotekeaFloatingBar(
    groups: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    isVertical: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val corner = RoundedCornerShape(size = NotekeaDimensions.CardRadius)

    val surface = modifier
        .shadow(elevation = SHADOW_DP.dp, shape = corner)
        .background(color = colors.surfaceContainerHigh, shape = corner)
        .border(
            width = NotekeaDimensions.BorderWidth,
            color = colors.outlineVariant,
            shape = corner
        )
        .padding(all = NotekeaDimensions.SpacingXs)

    val tools: @Composable () -> Unit = {
        groups.forEachIndexed { index, group ->
            if (index > 0) BarDivider(isVertical = isVertical)
            group()
        }
    }

    if (isVertical) {
        Column(
            modifier = surface,
            verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs / 2),
            horizontalAlignment = Alignment.CenterHorizontally
        ) { tools() }

        return
    }

    Row(
        modifier = surface,
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs / 2),
        verticalAlignment = Alignment.CenterVertically
    ) { tools() }
}

// The thin line between two groups, across the bar.
@Composable
private fun BarDivider(isVertical: Boolean) {
    val length = NotekeaDimensions.ControlHeight - NotekeaDimensions.SpacingXs

    val line = if (isVertical) {
        Modifier
            .padding(vertical = NotekeaDimensions.SpacingXs)
            .width(width = length)
            .height(height = NotekeaDimensions.BorderWidth)
    } else {
        Modifier
            .padding(horizontal = NotekeaDimensions.SpacingXs)
            .width(width = NotekeaDimensions.BorderWidth)
            .height(height = length)
    }

    Box(modifier = line.background(color = MaterialTheme.colorScheme.outline))
}

@Preview
@Composable
private fun NotekeaFloatingBarPreview() {
    NotekeaPreviewThemes {
        NotekeaFloatingBar(
            groups = listOf(
                {
                    NotekeaIconButton(icon = NotekeaIcons.Undo, label = PREVIEW_UNDO, onClick = {})
                    NotekeaIconButton(icon = NotekeaIcons.Redo, label = PREVIEW_REDO, onClick = {})
                },
                {
                    NotekeaIconButton(
                        icon = NotekeaIcons.Delete,
                        label = PREVIEW_DELETE,
                        onClick = {}
                    )
                }
            )
        )
    }
}
