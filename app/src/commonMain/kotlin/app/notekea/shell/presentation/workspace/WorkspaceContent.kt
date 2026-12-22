package app.notekea.shell.presentation.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.Shortcut
import app.notekea.core.presentation.designsystem.components.NotekeaActionRow
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.platform.LocalTitleBarSpace
import app.notekea.core.presentation.platform.keys
import app.notekea.resources.Res
import app.notekea.resources.workspace_empty_message
import app.notekea.resources.workspace_empty_title
import app.notekea.resources.workspace_start_clip
import app.notekea.resources.workspace_start_find
import app.notekea.resources.workspace_start_new
import app.notekea.resources.workspace_start_search
import app.notekea.resources.workspace_start_today
import app.notekea.shell.domain.EditorPane
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.tabs.TabKind
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_HEIGHT_DP = 320
private const val PREVIEW_WIDTH_DP = 900
private const val SPLIT_DROP_ZONE = 0.75f
private const val START_WIDTH_DP = 440

/**
 * The editor's panes side by side, each with its tabs above what its active tab shows ([paneContent]). A tab dropped
 * among its pane's tabs takes that place, on the other pane moves there, and on the right quarter of a single pane
 * splits it. A tab of [unsavedPaths] shows a dot; a pane without tabs offers [startActions].
 */
@Composable
fun WorkspaceContent(
    state: WorkspaceState,
    platformConventions: PlatformConventions,
    onIntent: (WorkspaceIntent) -> Unit,
    startActions: WorkspaceStartActions,
    unsavedPaths: Set<RelativePath>,
    modifier: Modifier = Modifier,
    paneContent: @Composable (pane: Int, path: RelativePath, kind: TabKind) -> Unit
) {
    val workspace = state.workspace

    val paneBounds = remember { mutableStateMapOf<Int, Rect>() }

    val onDrop = { path: RelativePath, position: Offset ->
        dropTarget(
            workspace,
            path,
            paneBounds,
            position
        )?.let { (pane, index) ->
            onIntent(
                WorkspaceIntent.OnTabMove(path, pane, index)
            )
        }

        Unit
    }

    Surface(
        modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row {
            workspace.panes.forEachIndexed { index, pane ->
                if (index > 0) PaneDivider()

                // Only the first pane's tabs meet the window's buttons (macOS, 1A).
                val titleBar = LocalTitleBarSpace
                    .current
                    ?.takeIf { index > 0 }
                    ?.withLeading(leading = 0.dp)
                    ?: LocalTitleBarSpace.current

                CompositionLocalProvider(LocalTitleBarSpace provides titleBar) {
                    PaneColumn(
                        pane,
                        index,
                        state,
                        platformConventions,
                        onIntent,
                        startActions,
                        unsavedPaths,
                        onDrop,
                        { paneBounds[index] = it },
                        paneContent
                    )
                }
            }
        }
    }
}

/**
 * Where the tab of [path] let go at [position] goes: the end of the other pane's tabs, or a new pane when it is let go
 * on the right edge of a single pane; null when it stays where it was.
 */
private fun dropTarget(
    workspace: Workspace,
    path: RelativePath,
    paneBounds: Map<Int, Rect>,
    position: Offset
): Pair<Int, Int>? {
    val from = workspace.find(path)?.first ?: return null

    val pane = paneBounds
        .entries
        .firstOrNull { (index, bounds) ->
            index in workspace.panes.indices && bounds.contains(position)
        }?.key ?: return null

    return when {
        workspace.isSplit && pane != from -> {
            pane to workspace.panes[pane].tabs.size
        }

        workspace.isSplit -> {
            null
        }

        position.x > paneBounds.getValue(pane).let { it.left + it.width * SPLIT_DROP_ZONE } -> {
            1 to
                0
        }

        else -> {
            null
        }
    }
}

@Composable
private fun RowScope.PaneColumn(
    pane: EditorPane,
    index: Int,
    state: WorkspaceState,
    platformConventions: PlatformConventions,
    onIntent: (WorkspaceIntent) -> Unit,
    startActions: WorkspaceStartActions,
    unsavedPaths: Set<RelativePath>,
    onDrop: (RelativePath, Offset) -> Unit,
    onBounds: (Rect) -> Unit,
    paneContent: @Composable (pane: Int, path: RelativePath, kind: TabKind) -> Unit
) {
    Column(
        Modifier
            .weight(weight = 1f)
            .fillMaxHeight()
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            .focusOnPress {
                if (state.workspace.activePane != index) {
                    onIntent(WorkspaceIntent.OnPaneFocus(index))
                }
            }
    ) {
        PaneTabs(
            pane,
            index,
            state,
            platformConventions,
            onIntent,
            startActions.onFindNote,
            unsavedPaths,
            onDrop
        )

        Box(Modifier.weight(1f).fillMaxSize()) {
            val path = pane.activePath

            if (path == null) {
                NoTabs(platformConventions, startActions)
            } else {
                paneContent(index, path, state.kindOf(path))
            }
        }
    }
}

/** A pane without any tab offers the ways to open one: find a note, a new note, today's note, search the notes. */
@Composable
private fun BoxScope.NoTabs(
    platformConventions: PlatformConventions,
    actions: WorkspaceStartActions
) {
    val keys = { shortcut: Shortcut ->
        shortcut.keys(platformConventions.operatingSystem)
    }

    EmptyState(
        stringResource(Res.string.workspace_empty_title),
        stringResource(Res.string.workspace_empty_message),
        Modifier.align(alignment = Alignment.Center).widthIn(max = START_WIDTH_DP.dp)
    ) {
        NotekeaActionRow(
            NotekeaIcons.Find,
            stringResource(Res.string.workspace_start_find),
            keys(platformConventions.quickSwitcherShortcut),
            actions.onFindNote
        )

        NotekeaActionRow(
            NotekeaIcons.NewNote,
            stringResource(Res.string.workspace_start_new),
            keys(platformConventions.newNoteShortcut),
            actions.onNewNote
        )

        NotekeaActionRow(
            NotekeaIcons.Today,
            stringResource(Res.string.workspace_start_today),
            keys(platformConventions.todayShortcut),
            actions.onToday
        )

        NotekeaActionRow(
            NotekeaIcons.SearchNotes,
            stringResource(Res.string.workspace_start_search),
            keys(platformConventions.searchNotesShortcut),
            actions.onSearchNotes
        )

        NotekeaActionRow(
            NotekeaIcons.Clip,
            stringResource(Res.string.workspace_start_clip),
            emptyList(),
            actions.onClipPage
        )
    }
}

@Composable
private fun PaneDivider() {
    Box(
        Modifier
            .width(width = NotekeaDimensions.BorderWidth)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outline)
    )
}

/** Calls [onPress] on every press inside the element, before anything inside handles it; nothing is consumed. */
private fun Modifier.focusOnPress(onPress: () -> Unit): Modifier = pointerInput(onPress) {
    awaitPointerEventScope {
        while (true) {
            if (awaitPointerEvent(pass = PointerEventPass.Initial).type == PointerEventType.Press) {
                onPress()
            }
        }
    }
}

@Preview
@Composable
private fun WorkspaceContentPreview() {
    val notes = listOf("Recipes/Arepas.md", "Welcome.md").map { RelativePath(it) }

    NotekeaPreviewThemes {
        Box(
            Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
        ) {
            WorkspaceContent(
                WorkspaceState(
                    notes
                        .fold(Workspace.EMPTY) { it, path -> it.open(path) }
                        .splitRight(),
                    tree = VaultTree.EMPTY.withFolder(RelativePath("Recipes"))
                ),
                PreviewPlatformConventions.linux,
                {},
                WorkspaceStartActions(),
                emptySet()
            ) { _, path, _ -> Text(path.value) }
        }
    }
}

@Preview
@Composable
private fun WorkspaceContentEmptyPreview() {
    NotekeaPreviewThemes {
        Box(
            Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
        ) {
            WorkspaceContent(
                WorkspaceState(),
                PreviewPlatformConventions.linux,
                {},
                WorkspaceStartActions(),
                emptySet()
            ) { _, path, _ -> Text(path.value) }
        }
    }
}
