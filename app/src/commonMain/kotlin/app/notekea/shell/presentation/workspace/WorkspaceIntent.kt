package app.notekea.shell.presentation.workspace

import androidx.compose.ui.unit.IntSize
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.presentation.FeedIntent
import kotlinx.coroutines.CompletableDeferred

sealed interface WorkspaceIntent {
    sealed interface SidePanel : WorkspaceIntent

    /** [isLoaded] is true once the first scan is done, when the last run's tabs can be restored. */
    data class OnTreeChange(
        val tree: VaultTree,
        val isLoaded: Boolean
    ) : WorkspaceIntent,
        FeedIntent

    /** Shows [path]'s tab, or adds it behind when [inBackground]. */
    data class OnOpen(
        val path: RelativePath,
        val inBackground: Boolean = false
    ) : WorkspaceIntent

    data class OnTabSelect(
        val pane: Int,
        val tab: Int
    ) : WorkspaceIntent

    data class OnTabClose(
        val pane: Int,
        val tab: Int
    ) : WorkspaceIntent

    data class OnCloseOthers(
        val pane: Int,
        val tab: Int
    ) : WorkspaceIntent

    /** `Mod+W`: the active tab closes. */
    data object OnCloseActive : WorkspaceIntent

    /** `Ctrl+Tab` ([step] 1) or `Ctrl+Shift+Tab` ([step] -1). */
    data class OnCycle(val step: Int) : WorkspaceIntent

    /** `Mod+1` to `Mod+9`. */
    data class OnJump(val number: Int) : WorkspaceIntent

    /** Opens [path] in the other pane, created if needed. */
    data class OnOpenBeside(val path: RelativePath) : WorkspaceIntent

    /** Shows [path] and [other] side by side. */
    data class OnCompare(
        val path: RelativePath,
        val other: RelativePath
    ) : WorkspaceIntent

    /** `Mod+Shift+D` or the tab menu's Split right: the active tab moves to a new pane on the right. */
    data object OnSplitRight : WorkspaceIntent

    /** A tab was dragged and dropped in [toPane] at [toIndex], or moved there from its menu. */
    data class OnTabMove(
        val path: RelativePath,
        val toPane: Int,
        val toIndex: Int
    ) : WorkspaceIntent

    data class OnPaneFocus(val pane: Int) : WorkspaceIntent

    data class OnRenamed(
        val from: RelativePath,
        val to: RelativePath
    ) : WorkspaceIntent

    data class OnDeleted(val path: RelativePath) : WorkspaceIntent

    /** A folder grid card for [path] came into view and shows its picture, at most [size] pixels. */
    data class OnCardShown(
        val path: RelativePath,
        val size: IntSize
    ) : WorkspaceIntent,
        FeedIntent

    /** The card for [path] left the screen, and its picture with it. */
    data class OnCardHidden(val path: RelativePath) :
        WorkspaceIntent,
        FeedIntent

    /** The vault or the window closes: [done] completes once the side panel and the tabs are saved as they are. */
    data class OnFlushRequest(val done: CompletableDeferred<Unit>) : WorkspaceIntent

    /** `Mod+Shift+\`, the toolbar's Outline or the panel's hide button. */
    data object OnSidePanelToggle : SidePanel

    data class OnSidePanelResize(val widthDp: Int) : SidePanel

    /** `Mod+Shift+O`: the active note's outline opens and takes the keyboard. */
    data object OnOutlineFocusRequest : SidePanel

    /** `Mod+L`: the chat's question field takes the keyboard, the panel shown. */
    data object OnChatFocusRequest : SidePanel
}
