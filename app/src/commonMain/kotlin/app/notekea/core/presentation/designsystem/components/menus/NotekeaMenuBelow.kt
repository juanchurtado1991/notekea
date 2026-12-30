package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/** A control, [height] tall, whose `open` shows [sections] in a menu right below it. */
@Composable
fun NotekeaMenuBelow(
    sections: List<List<NotekeaMenuItem>>,
    height: Dp,
    modifier: Modifier = Modifier,
    takesFocus: Boolean = true,
    control: @Composable (open: () -> Unit) -> Unit
) {
    val state = remember { NotekeaContextMenuState() }
    val below = with(LocalDensity.current) { Offset(0f, height.toPx()) }

    NotekeaContextMenuArea(
        sections,
        modifier,
        state,
        takesFocus = takesFocus
    ) { control { state.open(below) } }
}
