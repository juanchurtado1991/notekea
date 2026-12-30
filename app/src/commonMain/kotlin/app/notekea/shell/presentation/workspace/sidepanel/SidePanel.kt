package app.notekea.shell.presentation.workspace.sidepanel

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.sidebarSurface
import app.notekea.core.presentation.platform.label
import app.notekea.resources.Res
import app.notekea.resources.side_panel_chat
import app.notekea.resources.side_panel_minimize
import org.jetbrains.compose.resources.stringResource

/** The panel on the right of the editor: a header that minimizes it ([onHide]), then the [chat]. */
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
