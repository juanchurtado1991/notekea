package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

private const val PREVIEW_HEIGHT_DP = 160
private const val PREVIEW_MODIFIED = "Date modified, newest first"
private const val PREVIEW_NAME = "Name"
private const val PREVIEW_SORT = "Sort notes: name"
private const val PREVIEW_WIDTH_DP = 260

/**
 * An icon button that opens a menu of [sections] below itself, for a setting with a few choices (the tree's sort):
 * [icon] and [label] show the current choice, and items with [NotekeaMenuItem.isChecked] mark it in the menu. With
 * [takesFocus] false neither the button nor its menu take the keyboard, so a text keeps its selection.
 */
@Composable
fun NotekeaMenuButton(
    icon: ImageVector,
    label: String,
    sections: List<List<NotekeaMenuItem>>,
    modifier: Modifier = Modifier,
    takesFocus: Boolean = true,
    isMarked: Boolean = false,
    isColoredOnHover: Boolean = false
) {
    val menuState = remember { NotekeaContextMenuState() }

    val belowButton = with(LocalDensity.current) {
        Offset(
            0f,
            NotekeaDimensions.CompactControlSize.toPx()
        )
    }

    NotekeaContextMenuArea(
        sections,
        modifier,
        menuState,
        takesFocus = takesFocus
    ) {
        NotekeaIconButton(
            icon,
            label,
            { menuState.open(belowButton) },
            takesFocus = takesFocus,
            isMarked = isMarked,
            isColoredOnHover = isColoredOnHover
        )
    }
}

@Preview
@Composable
private fun NotekeaMenuButtonPreview() {
    NotekeaPreviewThemes {
        Box(
            Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
        ) {
            NotekeaMenuButton(
                NotekeaIcons.SortByName,
                PREVIEW_SORT,
                listOf(
                    listOf(
                        NotekeaMenuItem(PREVIEW_NAME, {}, isChecked = true),
                        NotekeaMenuItem(PREVIEW_MODIFIED, {}, isChecked = false)
                    )
                )
            )
        }
    }
}
