package app.notekea.shell.presentation.workspace.sidepanel

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.layout.NotekeaSplitPane
import app.notekea.core.presentation.designsystem.components.layout.PaneSide
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import kotlin.math.roundToInt

private const val EDITOR_MIN_WIDTH_DP = 480

/**
 * [content] with the side panel on its right, never leaving the notes narrower than [EDITOR_MIN_WIDTH_DP]; when even
 * its narrowest width does not fit, it floats over them.
 */
@Composable
fun WithSidePanel(
    preferences: SidePanelPreferences,
    sidePanel: SidePanelHost,
    platformConventions: PlatformConventions,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier) {
        val room = maxWidth - EDITOR_MIN_WIDTH_DP.dp
        val isOverlay = room < SidePanelPreferences.MIN_WIDTH_DP.dp

        val maxPanelWidth = minOf(SidePanelPreferences.MAX_WIDTH_DP.dp, if (isOverlay) maxWidth else room)

        SideEffect {
            sidePanel.isOverlay = isOverlay
            if (!isOverlay) sidePanel.isOverlayOpen = false
        }

        NotekeaSplitPane(
            minOf(preferences.widthDp.dp, maxPanelWidth),
            {
                sidePanel.onIntent(
                    WorkspaceIntent.OnSidePanelResize(it.value.roundToInt())
                )
            },
            if (isOverlay) sidePanel.isOverlayOpen else preferences.isVisible,
            SidePanelPreferences.MIN_WIDTH_DP.dp,
            maxPanelWidth,
            {
                SidePanel(
                    platformConventions,
                    { sidePanel.onIntent(WorkspaceIntent.OnSidePanelToggle) },
                    chat = { sidePanel.chat(sidePanel.chatFocus) }
                )
            },
            content,
            panelSide = PaneSide.END,
            isOverlay = isOverlay
        )
    }
}
