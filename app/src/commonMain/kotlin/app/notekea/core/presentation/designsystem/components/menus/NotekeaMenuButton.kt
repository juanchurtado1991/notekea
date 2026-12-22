package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
 * An icon button that opens a menu below itself, for a setting with a few choices. With [takesFocus] false neither the
 * button nor its menu takes the keyboard, so a text keeps its selection.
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
    NotekeaMenuBelow(
        sections,
        NotekeaDimensions.CompactControlSize,
        modifier,
        takesFocus
    ) { open ->
        NotekeaIconButton(
            icon,
            label,
            open,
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
