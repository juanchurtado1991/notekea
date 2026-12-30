package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

/**
 * A row of toolbar buttons on the page (the editor's formatting bar): [groups] separated by thin lines in one outlined
 * capsule.
 */
@Composable
fun NotekeaToolbarGroups(
    groups: List<@Composable RowScope.() -> Unit>,
    modifier: Modifier = Modifier
) {
    val shape = MaterialTheme.shapes.medium

    Row(
        modifier
            .clip(shape = shape)
            .border(
                width = NotekeaDimensions.BorderWidth,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = shape
            ).padding(
                NotekeaDimensions.SpacingXs,
                NotekeaDimensions.SpacingXs / 2
            ),
        Arrangement.spacedBy(NotekeaDimensions.SpacingXs),
        Alignment.CenterVertically
    ) {
        groups.forEachIndexed { index, group ->
            if (index > 0) GroupDivider()
            group()
        }
    }
}

@Composable
private fun GroupDivider() {
    Box(
        Modifier
            .padding(horizontal = NotekeaDimensions.SpacingXs / 2)
            .width(width = NotekeaDimensions.BorderWidth)
            .height(height = NotekeaDimensions.IconSize + NotekeaDimensions.SpacingXs)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}
