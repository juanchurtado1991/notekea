package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_CHOICE = "Whole vault"
private const val PREVIEW_HEIGHT_DP = 120
private const val PREVIEW_WIDTH_DP = 260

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

@Preview
@Composable
private fun NotekeaMenuBelowPreview() {
    NotekeaPreviewThemes {
        Box(
            Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
        ) {
            NotekeaMenuBelow(
                listOf(
                    listOf(
                        NotekeaMenuItem(PREVIEW_CHOICE, {}, isChecked = true)
                    )
                ),
                NotekeaDimensions.PushButtonHeight
            ) { open -> NotekeaButton(PREVIEW_CHOICE, open) }
        }
    }
}
