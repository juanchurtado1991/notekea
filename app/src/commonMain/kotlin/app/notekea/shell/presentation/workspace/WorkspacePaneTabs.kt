package app.notekea.shell.presentation.workspace

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.TestTags
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTabStrip
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTabStripItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.platform.LocalGraphOpener
import app.notekea.core.presentation.platform.label
import app.notekea.resources.Res
import app.notekea.resources.charts_title
import app.notekea.resources.graph_open_note
import app.notekea.resources.tab_all
import app.notekea.resources.tab_close
import app.notekea.resources.tab_close_others
import app.notekea.resources.tab_graph
import app.notekea.resources.tab_kanban
import app.notekea.resources.tab_move_to_other_pane
import app.notekea.resources.tab_new
import app.notekea.resources.tab_split_right
import app.notekea.resources.tab_study
import app.notekea.resources.tab_suggestions
import app.notekea.resources.tab_tasks
import app.notekea.resources.tab_unsaved
import app.notekea.shell.domain.EditorPane
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.tabs.TabKind
import app.notekea.tree.presentation.filepreview.fileIconOf
import app.notekea.tree.presentation.filepreview.fileTintOf
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PaneTabs(
    pane: EditorPane,
    index: Int,
    state: WorkspaceState,
    platformConventions: PlatformConventions,
    onIntent: (WorkspaceIntent) -> Unit,
    onNewTab: () -> Unit,
    unsavedPaths: Set<RelativePath>,
    onDrop: (RelativePath, Offset) -> Unit
) {
    val operatingSystem = platformConventions.operatingSystem

    val menu = tabMenu(
        state,
        index,
        platformConventions,
        onIntent
    )

    val unsaved = stringResource(Res.string.tab_unsaved)

    NotekeaTabStrip(
        pane.tabs.map { path ->
            NotekeaTabStripItem(
                path.value,
                tabLabelOf(path, state.kindOf(path)),
                tabIconOf(path, state.kindOf(path)),
                iconTint = fileTintOf(path = path).takeIf {
                    state.kindOf(path = path) == TabKind.FILE
                },
                unsavedLabel = unsaved.takeIf {
                    path in unsavedPaths
                }
            )
        },
        pane.active,
        state.workspace.activePane == index,
        stringResource(Res.string.tab_close),
        allTabsLabel = stringResource(Res.string.tab_all),
        onSelect = {
            onIntent(
                WorkspaceIntent.OnTabSelect(index, it)
            )
        },
        onClose = {
            onIntent(
                WorkspaceIntent.OnTabClose(index, it)
            )
        },
        onDrop = { tab, position -> onDrop(pane.tabs[tab], position) },
        onReorder = { from, to ->
            onIntent(
                WorkspaceIntent.OnTabMove(
                    pane.tabs[from],
                    index,
                    to
                )
            )
        },
        modifier = Modifier.testTag(TestTags.TABS),
        menuOf = menu
    ) {
        NotekeaIconButton(
            NotekeaIcons.NewTab,
            stringResource(Res.string.tab_new),
            onNewTab,
            shortcutHint = platformConventions.quickSwitcherShortcut.label(
                operatingSystem
            ),
            takesFocus = false
        )
    }
}

/**
 * A tab's menu: close it, close the others, and split right (or, with two panes, move it to the other one); a note's
 * tab also opens the note's graph.
 */
@Composable
private fun tabMenu(
    state: WorkspaceState,
    pane: Int,
    platformConventions: PlatformConventions,
    onIntent: (WorkspaceIntent) -> Unit
): (Int) -> List<List<NotekeaMenuItem>> {
    val operatingSystem = platformConventions.operatingSystem
    val close = stringResource(Res.string.tab_close)
    val closeOthers = stringResource(Res.string.tab_close_others)
    val split = stringResource(Res.string.tab_split_right)
    val moveToOther = stringResource(Res.string.tab_move_to_other_pane)
    val openGraph = LocalGraphOpener.current
    val graphLabel = stringResource(Res.string.graph_open_note)
    val workspace = state.workspace

    return { tab ->
        val path = workspace.panes[pane].tabs[tab]

        val move = if (workspace.isSplit) {
            NotekeaMenuItem(
                moveToOther,
                {
                    onIntent(
                        WorkspaceIntent.OnTabMove(
                            path,
                            1 - pane,
                            Int.MAX_VALUE
                        )
                    )
                }
            )
        } else {
            NotekeaMenuItem(
                split,
                {
                    onIntent(
                        WorkspaceIntent.OnTabMove(path, 1, 0)
                    )
                },
                shortcutHint = platformConventions.splitRightShortcut.label(
                    operatingSystem
                )
            )
        }

        listOf(
            listOf(
                NotekeaMenuItem(
                    close,
                    {
                        onIntent(
                            WorkspaceIntent.OnTabClose(pane, tab)
                        )
                    },
                    shortcutHint = platformConventions.closeTabShortcut.label(
                        operatingSystem
                    )
                ),
                NotekeaMenuItem(
                    closeOthers,
                    {
                        onIntent(
                            WorkspaceIntent.OnCloseOthers(pane, tab)
                        )
                    },
                    enabled = workspace.panes[pane].tabs.size > 1
                )
            ),
            listOf(move),
            listOfNotNull(
                openGraph
                    ?.takeIf {
                        state.kindOf(path = path) == TabKind.NOTE
                    }?.let { open ->
                        NotekeaMenuItem(
                            graphLabel,
                            { open(path) },
                            NotekeaIcons.Graph
                        )
                    }
            )
        ).filter { it.isNotEmpty() }
    }
}

/** A tab's name, as its tab and the status bar show it; null [kind] for a path not known yet. */
@Composable
internal fun tabLabelOf(
    path: RelativePath,
    kind: TabKind?
): String = when (kind) {
    TabKind.NOTE -> path.nameWithoutExtension
    TabKind.GRAPH -> stringResource(Res.string.tab_graph)
    TabKind.QUERY -> stringResource(Res.string.tab_kanban)
    TabKind.TASKS -> stringResource(Res.string.tab_tasks)
    TabKind.STUDY -> stringResource(Res.string.tab_study)
    TabKind.CHARTS -> stringResource(Res.string.charts_title)
    TabKind.SUGGESTIONS -> stringResource(Res.string.tab_suggestions)
    TabKind.CHART -> ChartFile.nameOf(path)
    else -> path.name
}

internal fun tabIconOf(
    path: RelativePath,
    kind: TabKind?
): ImageVector = when (kind) {
    TabKind.NOTE -> NotekeaIcons.Note
    TabKind.FOLDER -> NotekeaIcons.Folder
    TabKind.GRAPH -> NotekeaIcons.Graph
    TabKind.QUERY -> NotekeaIcons.Kanban
    TabKind.TASKS -> NotekeaIcons.Tasks
    TabKind.STUDY -> NotekeaIcons.Study
    TabKind.CHARTS, TabKind.CHART -> NotekeaIcons.Chart
    TabKind.SUGGESTIONS -> NotekeaIcons.Suggestions
    TabKind.MISSING -> NotekeaIcons.MissingFile
    TabKind.FILE -> fileIconOf(path)
    null -> NotekeaIcons.OtherFile
}

@Preview
@Composable
private fun tabLabelOfPreview() {
    NotekeaPreviewThemes { Text(tabLabelOf(RelativePath("Recipes/Arepas.md"), TabKind.NOTE)) }
}

@Preview
@Composable
private fun PaneTabsPreview() {
    val notes = listOf("Recipes/Arepas.md", "Welcome.md").map { RelativePath(it) }
    val workspace = notes.fold(Workspace.EMPTY) { it, path -> it.open(path) }

    NotekeaPreviewThemes {
        PaneTabs(
            workspace.panes.first(),
            0,
            WorkspaceState(workspace, tree = VaultTree.EMPTY),
            PreviewPlatformConventions.linux,
            {},
            {},
            setOf(notes.last()),
            { _, _ -> }
        )
    }
}
