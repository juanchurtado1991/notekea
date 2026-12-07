package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.sidebarSurface

private const val DIVIDER_WIDTH_DP = 20
private const val BADGE_DP = 16
private const val BADGE_MOST = 99
private const val BADGE_PADDING_DP = 3
private const val PREVIEW_HEIGHT_DP = 260

/**
 * A narrow strip of icon buttons along the window's edge that stays when the panel beside it is hidden, with tooltips.
 * [items] leave the keyboard where it was, [toolItems] follow under a short line; [bottomItems] sit at the bottom and
 * Tab reaches them; [header] tops them all; [label] names the strip for screen readers.
 */
@Composable
fun NotekeaToolRail(
    items: List<NotekeaToolRailItem>,
    label: String,
    modifier: Modifier = Modifier,
    toolItems: List<NotekeaToolRailItem> = emptyList(),
    bottomItems: List<NotekeaToolRailItem> = emptyList(),
    header: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme

    Row(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(width = NotekeaDimensions.ToolRailWidth)
                .fillMaxHeight()
                .background(color = colors.sidebarSurface)
                .padding(vertical = NotekeaDimensions.SpacingS)
                .semantics { contentDescription = label }
                .selectableGroup(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
        ) {
            header?.let {
                it()
                Spacer(modifier = Modifier.height(height = NotekeaDimensions.SpacingXs))
            }

            items.forEach { RailButton(item = it, takesFocus = false) }

            if (toolItems.isNotEmpty()) RailDivider()

            toolItems.forEach { RailButton(item = it, takesFocus = false) }

            Spacer(modifier = Modifier.weight(weight = 1f))

            bottomItems.forEach { RailButton(item = it, takesFocus = true) }
        }

        Box(
            modifier = Modifier
                .width(width = NotekeaDimensions.BorderWidth)
                .fillMaxHeight()
                .background(color = colors.outlineVariant)
        )
    }
}

/** The short line between the rail's groups. */
@Composable
private fun RailDivider() {
    Box(
        modifier = Modifier
            .padding(vertical = NotekeaDimensions.SpacingXs)
            .width(width = DIVIDER_WIDTH_DP.dp)
            .height(height = NotekeaDimensions.BorderWidth)
            .background(color = MaterialTheme.colorScheme.outline)
    )
}

/** One button of the rail, on the selected color while [NotekeaToolRailItem.isSelected], its tooltip beside it. */
@Composable
private fun RailButton(item: NotekeaToolRailItem, takesFocus: Boolean) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .background(
                color = if (item.isSelected) colors.primaryContainer else colors.sidebarSurface,
                shape = MaterialTheme.shapes.small
            )
            .semantics {
                selected = item.isSelected
                val said = item.countLabel?.takeIf { item.count > 0 }
                said?.let { stateDescription = it }
            }
    ) {
        NotekeaIconButton(
            icon = item.icon,
            label = item.label,
            onClick = item.onClick,
            shortcutHint = item.shortcutHint,
            takesFocus = takesFocus,
            isTooltipBeside = true
        )

        if (item.count > 0) {
            CountBadge(
                count = item.count,
                modifier = Modifier.align(alignment = Alignment.TopEnd)
            )
        }
    }
}

// How many wait behind the button, over its corner; past 99 it says 99+.
@Composable
private fun CountBadge(count: Int, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val text = if (count > BADGE_MOST) "$BADGE_MOST+" else "$count"

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = BADGE_DP.dp, minHeight = BADGE_DP.dp)
            .background(color = colors.primary, shape = CircleShape)
            .padding(horizontal = BADGE_PADDING_DP.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onPrimary,
            maxLines = 1
        )
    }
}

@Preview
@Composable
private fun NotekeaToolRailPreview() {
    NotekeaPreviewThemes {
        NotekeaToolRail(
            items = listOf(
                NotekeaToolRailItem(
                    icon = NotekeaIcons.Files,
                    label = "Files",
                    onClick = {},
                    isSelected = true
                ),
                NotekeaToolRailItem(icon = NotekeaIcons.Find, label = "Search notes", onClick = {}),
                NotekeaToolRailItem(icon = NotekeaIcons.NewNote, label = "New note", onClick = {})
            ),
            label = "Sidebar tools",
            modifier = Modifier.height(height = PREVIEW_HEIGHT_DP.dp)
        )
    }
}
