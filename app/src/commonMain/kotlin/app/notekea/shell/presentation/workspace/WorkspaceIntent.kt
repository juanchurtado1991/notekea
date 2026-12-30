package app.notekea.shell.presentation.workspace

import androidx.compose.ui.unit.IntSize
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.VaultTree
import app.notekea.core.ui.mvi.FeedIntent
import kotlinx.coroutines.CompletableDeferred

sealed interface WorkspaceIntent {
    sealed interface SidePanel : WorkspaceIntent

    data class OnTreeChange(val tree: VaultTree, val isLoaded: Boolean) :
        WorkspaceIntent,
        FeedIntent

    data class OnOpen(val path: RelativePath, val inBackground: Boolean = false) : WorkspaceIntent

    data class OnTabSelect(val pane: Int, val tab: Int) : WorkspaceIntent

    data class OnTabClose(val pane: Int, val tab: Int) : WorkspaceIntent

    data class OnCloseOthers(val pane: Int, val tab: Int) : WorkspaceIntent

    data object OnCloseActive : WorkspaceIntent

    data class OnCycle(val step: Int) : WorkspaceIntent

    data class OnJump(val number: Int) : WorkspaceIntent

    data class OnOpenBeside(val path: RelativePath) : WorkspaceIntent

    data class OnCompare(val path: RelativePath, val other: RelativePath) : WorkspaceIntent

    data object OnSplitRight : WorkspaceIntent

    data class OnTabMove(
        val path: RelativePath,
        val toPane: Int,
        val toIndex: Int
    ) : WorkspaceIntent

    data class OnPaneFocus(val pane: Int) : WorkspaceIntent

    data class OnRenamed(val from: RelativePath, val to: RelativePath) : WorkspaceIntent

    data class OnDeleted(val path: RelativePath) : WorkspaceIntent

    data class OnCardShown(val path: RelativePath, val size: IntSize) :
        WorkspaceIntent,
        FeedIntent

    data class OnCardHidden(val path: RelativePath) :
        WorkspaceIntent,
        FeedIntent

    data class OnFlushRequest(val done: CompletableDeferred<Unit>) : WorkspaceIntent

    data object OnSidePanelToggle : SidePanel

    data class OnSidePanelResize(val widthDp: Int) : SidePanel

    data object OnOutlineFocusRequest : SidePanel

    data object OnChatFocusRequest : SidePanel
}
