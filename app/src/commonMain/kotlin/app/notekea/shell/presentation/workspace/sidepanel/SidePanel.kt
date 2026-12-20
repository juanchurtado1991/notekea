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
 * The panel on the right of the editor, the chat's since 2026-12-18 (a note's outline is at its edge, its connections
 * at its foot and its info under its title): a header with the button that minimizes it ([onHide]), then the [chat].
 */
@Composable
fun SidePanel(
    platformConventions: PlatformConventions,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
    chat: @Composable () -> Unit = {}
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.sidebarSurface
    ) {
        Column(modifier = Modifier.padding(vertical = NotekeaDimensions.SpacingXs)) {
            PanelHeader(platformConventions = platformConventions, onHide = onHide)
            chat()
        }
    }
}

/** The panel's title and the button that minimizes it. */
@Composable
private fun PanelHeader(platformConventions: PlatformConventions, onHide: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(
            start = NotekeaDimensions.SpacingM,
            end = NotekeaDimensions.SpacingXs,
            bottom = NotekeaDimensions.SpacingXs
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(resource = Res.string.side_panel_chat),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.weight(weight = 1f))

        NotekeaIconButton(
            icon = NotekeaIcons.Minimize,
            label = stringResource(resource = Res.string.side_panel_minimize),
            onClick = onHide,
            shortcutHint = platformConventions.toggleSidePanelShortcut.label(
                operatingSystem = platformConventions.operatingSystem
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
            modifier = Modifier.size(width = PREVIEW_WIDTH_DP.dp, height = PREVIEW_HEIGHT_DP.dp)
        ) {
            SidePanel(
                platformConventions = EditorPreviewData.platformConventions,
                onHide = {},
                chat = { Text(text = PREVIEW_CHAT) }
            )
        }
    }
}
