package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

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
