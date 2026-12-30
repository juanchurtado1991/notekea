package app.notekea.core.designsystem.components.menus

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import app.notekea.core.designsystem.components.NotekeaIconButton
import app.notekea.core.designsystem.theme.NotekeaDimensions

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
