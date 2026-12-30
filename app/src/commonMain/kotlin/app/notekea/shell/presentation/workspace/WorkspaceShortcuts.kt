package app.notekea.shell.presentation.workspace

import androidx.compose.runtime.Composable
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.platform.WindowShortcut

@Composable
fun WorkspaceShortcuts(
    platformConventions: PlatformConventions,
    onIntent: (WorkspaceIntent) -> Unit,
    onSidePanelToggle: () -> Unit
) {
    WindowShortcut(platformConventions.closeTabShortcut) {
        onIntent(WorkspaceIntent.OnCloseActive)
    }

    WindowShortcut(platformConventions.nextTabShortcut) {
        onIntent(WorkspaceIntent.OnCycle(1))
    }

    WindowShortcut(platformConventions.previousTabShortcut) {
        onIntent(WorkspaceIntent.OnCycle(-1))
    }

    WindowShortcut(platformConventions.splitRightShortcut) {
        onIntent(WorkspaceIntent.OnSplitRight)
    }

    platformConventions.goToTabShortcuts.forEachIndexed { index, shortcut ->
        WindowShortcut(shortcut) { onIntent(WorkspaceIntent.OnJump(index + 1)) }
    }

    WindowShortcut(platformConventions.toggleSidePanelShortcut) { onSidePanelToggle() }

    WindowShortcut(platformConventions.outlineShortcut) {
        onIntent(WorkspaceIntent.OnOutlineFocusRequest)
    }

    WindowShortcut(platformConventions.chatShortcut) {
        onIntent(WorkspaceIntent.OnChatFocusRequest)
    }
}
