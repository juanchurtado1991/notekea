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
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val SHADOW_DP = 6

/** A floating tool bar of [groups] separated by thin lines, vertical when [isVertical]. */
@Composable
fun NotekeaFloatingBar(
    groups: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    isVertical: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val corner = RoundedCornerShape(NotekeaDimensions.CardRadius)

    val surface = modifier
        .shadow(elevation = SHADOW_DP.dp, shape = corner)
        .background(color = colors.surfaceContainerHigh, shape = corner)
        .border(
            width = NotekeaDimensions.BorderWidth,
            color = colors.outlineVariant,
            shape = corner
        ).padding(NotekeaDimensions.SpacingXs)

    val tools: @Composable () -> Unit = {
        groups.forEachIndexed { index, group ->
            if (index > 0) BarDivider(isVertical)
            group()
        }
    }

    if (isVertical) {
        Column(
            surface,
            Arrangement.spacedBy(NotekeaDimensions.SpacingXs / 2),
            Alignment.CenterHorizontally
        ) { tools() }

        return
    }

    Row(
        surface,
        Arrangement.spacedBy(NotekeaDimensions.SpacingXs / 2),
        Alignment.CenterVertically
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
            .height(NotekeaDimensions.BorderWidth)
    } else {
        Modifier
            .padding(horizontal = NotekeaDimensions.SpacingXs)
            .width(width = NotekeaDimensions.BorderWidth)
            .height(length)
    }

    Box(line.background(MaterialTheme.colorScheme.outline))
}
