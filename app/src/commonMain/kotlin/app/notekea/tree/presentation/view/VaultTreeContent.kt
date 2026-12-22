package app.notekea.tree.presentation.view

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.domain.stacksAlertButtons
import app.notekea.core.presentation.designsystem.components.layout.NotekeaSplitPane
import app.notekea.core.presentation.designsystem.components.layout.NotekeaTitleBarBand
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.sidebarSurface
import app.notekea.core.presentation.platform.LocalTitleBarSpace
import app.notekea.tree.domain.TreePreferences
import app.notekea.tree.presentation.VaultSidebar
import app.notekea.tree.presentation.filepreview.NoteDetailsPanel
import app.notekea.tree.presentation.filepreview.PreviewNoteContent
import app.notekea.tree.presentation.model.TreeNotice
import app.notekea.tree.presentation.model.TreePreviewData
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import kotlin.math.roundToInt

private const val PREVIEW_HEIGHT_DP = 480
private const val PREVIEW_NARROW_WIDTH_DP = 640
private const val PREVIEW_WIDTH_DP = 900

/**
 * Stateless vault workspace: the tool rail on the left edge (its buttons beyond the tree doing [rail]'s actions, the
 * side panel's selected while [isSidePanelVisible]), the resizable, hideable sidebar with the tree and, beside it,
 * [content]: the editor's tabs and panes. In a narrow window the sidebar floats over them.
 */
@Composable
fun VaultTreeContent(
    state: VaultTreeState,
    vaultName: String,
    onIntent: (VaultTreeIntent) -> Unit,
    rail: SidebarRailActions,
    modifier: Modifier = Modifier,
    isSidePanelVisible: Boolean = false,
    content: @Composable () -> Unit
) {
    Surface(
        modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.sidebarSurface,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        BoxWithConstraints {
            val isOverlay = maxWidth < TreePreferences.SIDEBAR_OVERLAY_BELOW_DP.dp

            val titleBar = LocalTitleBarSpace.current
            val isTreeShown = !state.isSidebarCollapsed && !isOverlay
            val railWidth = NotekeaDimensions.ToolRailWidth

            Row {
                // On macOS the window's buttons sit in the sidebar's color, over the rail and the tree (1A).
                Column {
                    NotekeaTitleBarBand(
                        Modifier.width(NotekeaDimensions.ToolRailWidth)
                    )

                    SidebarRail(
                        state,
                        onIntent,
                        rail,
                        isSidePanelVisible
                    )
                }

                NotekeaSplitPane(
                    state.sidebarWidthDp.dp,
                    {
                        onIntent(VaultTreeIntent.OnSidebarResize(it.value.roundToInt()))
                    },
                    !state.isSidebarCollapsed,
                    TreePreferences.MIN_SIDEBAR_WIDTH_DP.dp,
                    TreePreferences.MAX_SIDEBAR_WIDTH_DP.dp,
                    {
                        Column {
                            NotekeaTitleBarBand(Modifier.fillMaxWidth())
                            VaultSidebar(state, vaultName, onIntent)
                        }
                    },
                    {
                        // Without the tree beside them, the tabs leave the window buttons their room.
                        CompositionLocalProvider(
                            LocalTitleBarSpace provides titleBar?.withLeading(
                                if (isTreeShown) 0.dp else titleBar.leading - railWidth
                            )
                        ) { NoteDetailsPanel(state, content) }
                    },
                    isOverlay = isOverlay
                )
            }
        }
    }

    TreeQuestions(state, onIntent)
}

@Composable
private fun TreeQuestions(state: VaultTreeState, onIntent: (VaultTreeIntent) -> Unit) {
    val asked = state.pendingDelete
    val conventions = state.platformConventions
    val confirm = { onIntent(VaultTreeIntent.OnDeleteConfirm) }
    val dismiss = { onIntent(VaultTreeIntent.OnDeleteCancel) }

    when (asked.size) {
        0 -> {}

        1 -> {
            DeleteEntryDialog(
                asked.single(),
                state.tree,
                conventions.dialogButtonOrder,
                confirm,
                dismiss,
                conventions.stacksAlertButtons
            )
        }

        else -> {
            DeleteEntriesDialog(
                asked.size,
                conventions.dialogButtonOrder,
                confirm,
                dismiss,
                conventions.stacksAlertButtons
            )
        }
    }
}

@Composable
private fun VaultTreeContentPreviewFrame(state: VaultTreeState, widthDp: Int = PREVIEW_WIDTH_DP) {
    NotekeaPreviewThemes {
        VaultTreeContent(
            state,
            TreePreviewData.VAULT_NAME,
            {},
            SidebarRailActions(),
            Modifier.width(width = widthDp.dp).height(PREVIEW_HEIGHT_DP.dp)
        ) { PreviewNoteContent(state.selectedPath) }
    }
}

@Preview
@Composable
private fun VaultTreeContentPreview() {
    VaultTreeContentPreviewFrame(TreePreviewData.state())
}

@Preview
@Composable
private fun VaultTreeContentNarrowWindowPreview() {
    VaultTreeContentPreviewFrame(
        TreePreviewData.state(),
        PREVIEW_NARROW_WIDTH_DP
    )
}

@Preview
@Composable
private fun VaultTreeContentLoadingPreview() {
    VaultTreeContentPreviewFrame(
        TreePreviewData.state(selected = null).copy(isLoading = true)
    )
}

@Preview
@Composable
private fun VaultTreeContentEmptyPreview() {
    VaultTreeContentPreviewFrame(
        TreePreviewData.state(selected = null).copy(rows = emptyList())
    )
}

@Preview
@Composable
private fun VaultTreeContentSidebarHiddenPreview() {
    VaultTreeContentPreviewFrame(TreePreviewData.state().copy(isSidebarCollapsed = true))
}

@Preview
@Composable
private fun VaultTreeContentLinksUpdatedPreview() {
    VaultTreeContentPreviewFrame(
        TreePreviewData.state().copy(
            notice = TreeNotice.LinksUpdated(
                listOf("2026-10-20", "Welcome"),
                0
            )
        )
    )
}

@Preview
@Composable
private fun VaultTreeContentDeletePreview() {
    VaultTreeContentPreviewFrame(
        TreePreviewData.state().copy(pendingDelete = listOf(RelativePath("Projects")))
    )
}
