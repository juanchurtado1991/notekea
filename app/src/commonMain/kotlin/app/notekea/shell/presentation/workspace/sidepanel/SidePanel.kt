package app.notekea.shell.presentation.workspace.sidepanel

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.sidebarSurface
import app.notekea.core.presentation.platform.label
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.resources.Res
import app.notekea.resources.side_panel_chat
import app.notekea.resources.side_panel_minimize
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_CHAT = "The chat"
private const val PREVIEW_HEIGHT_DP = 480
private const val PREVIEW_WIDTH_DP = 300

/**
 * The panel on the right of the editor, the chat's (a note's outline is at its edge, its connections at its foot and
 * its info under its title): a header with the button that minimizes it ([onHide]), then the [chat].
 */
@Composable
fun SidePanel(
    platformConventions: PlatformConventions,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
    chat: @Composable () -> Unit = {}
) {
    Surface(
        modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.sidebarSurface
    ) {
        Column(Modifier.padding(vertical = NotekeaDimensions.SpacingXs)) {
            PanelHeader(platformConventions, onHide)
            chat()
        }
    }
}

/** The panel's title and the button that minimizes it. */
@Composable
private fun PanelHeader(platformConventions: PlatformConventions, onHide: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(
            NotekeaDimensions.SpacingM,
            end = NotekeaDimensions.SpacingXs,
            bottom = NotekeaDimensions.SpacingXs
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(Res.string.side_panel_chat),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.weight(1f))

        NotekeaIconButton(
            NotekeaIcons.Minimize,
            stringResource(Res.string.side_panel_minimize),
            onHide,
            shortcutHint = platformConventions.toggleSidePanelShortcut.label(
                platformConventions.operatingSystem
            ),
            takesFocus = false
        )
    }
}

@Preview
@Composable
private fun SidePanelPreview() {
    NotekeaPreviewThemes {
        Surface(
            Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
        ) {
            SidePanel(
                EditorPreviewData.platformConventions,
                {},
                chat = { Text(PREVIEW_CHAT) }
            )
        }
    }
}
