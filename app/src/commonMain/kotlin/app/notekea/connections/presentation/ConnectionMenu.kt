package app.notekea.connections.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.connections_open
import app.notekea.resources.related_open_beside
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_ROW = "Right-click here"

/** A note's row in Connections, with its menu: Open ([onOpen]) and Open to the side ([onOpenBeside]). */
@Composable
fun ConnectionMenu(onOpen: () -> Unit, onOpenBeside: () -> Unit, content: @Composable () -> Unit) {
    val open = stringResource(Res.string.connections_open)
    val beside = stringResource(Res.string.related_open_beside)

    NotekeaContextMenuArea(
        listOf(
            listOf(
                NotekeaMenuItem(open, onOpen, NotekeaIcons.Note),
                NotekeaMenuItem(
                    beside,
                    onOpenBeside,
                    NotekeaIcons.SidePanel
                )
            )
        ),
        content = content
    )
}

@Preview
@Composable
private fun ConnectionMenuPreview() {
    NotekeaPreviewThemes {
        ConnectionMenu({}, {}) { Text(PREVIEW_ROW) }
    }
}
