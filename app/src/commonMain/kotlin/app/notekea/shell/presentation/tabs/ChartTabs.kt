package app.notekea.shell.presentation.tabs

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.charts.presentation.ChartsEffect
import app.notekea.charts.presentation.ChartsIntent
import app.notekea.charts.presentation.ChartsState
import app.notekea.charts.presentation.ChartsViewModel
import app.notekea.charts.presentation.chartName
import app.notekea.charts.presentation.view.ChartCardActions
import app.notekea.charts.presentation.view.ChartDeleteDialog
import app.notekea.charts.presentation.view.ChartEditor
import app.notekea.charts.presentation.view.ChartEditorActions
import app.notekea.charts.presentation.view.ChartPicture
import app.notekea.charts.presentation.view.ChartSamples
import app.notekea.charts.presentation.view.ChartsContent
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.presentation.ChartNameDialog
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.resources.Res
import app.notekea.resources.charts_loading
import app.notekea.resources.charts_unreadable
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.vaultViewModelKey
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The Charts tab: the vault's charts, each opening in its own tab; New chart asks for a name, and Delete asks first,
 * saying the notes that show the chart.
 */
@Composable
internal fun ChartsTab(vaultPath: String, platformConventions: PlatformConventions) {
    val charts = chartsOf(vaultPath = vaultPath)
    val state by charts.state.collectAsState()

    val actions = remember(charts) { cardActionsOf(charts = charts) }

    ChartsContent(
        state = state,
        onCreate = { charts.onIntent(intent = ChartsIntent.OnCreate) },
        onFind = { charts.onIntent(intent = ChartsIntent.OnFindChange(text = it)) },
        actions = actions
    )

    state.renaming?.let {
        ChartNameDialog(
            charts = emptyList(),
            platformConventions = platformConventions,
            onName = { name -> charts.onIntent(intent = ChartsIntent.OnRenameNamed(name = name)) },
            onPick = {},
            onDismiss = { charts.onIntent(intent = ChartsIntent.OnRenameDismiss) },
            error = state.nameError,
            current = it.chartName
        )
    }

    if (state.isNaming) {
        ChartNameDialog(
            charts = emptyList(),
            error = state.nameError,
            platformConventions = platformConventions,
            onName = { charts.onIntent(intent = ChartsIntent.OnCreateNamed(name = it)) },
            onPick = {},
            onDismiss = { charts.onIntent(intent = ChartsIntent.OnNameDismiss) }
        )
    }

    state.deleting?.let {
        ChartDeleteDialog(
            deletion = it,
            platformConventions = platformConventions,
            onConfirm = { charts.onIntent(intent = ChartsIntent.OnDeleteConfirm) },
            onDismiss = { charts.onIntent(intent = ChartsIntent.OnDeleteDismiss) }
        )
    }
}

/** A chart in its editor, once read; one that is no JSON Canvas says so. Another chart is another editor. */
@Composable
internal fun ChartTab(path: RelativePath, vaultPath: String) {
    key(path) { ChartPane(path = path, vaultPath = vaultPath) }
}

@Composable
private fun ChartPane(path: RelativePath, vaultPath: String) {
    val charts = chartsOf(vaultPath = vaultPath)

    val chart by remember(charts, path) {
        charts
            .state
            .map {
                it.open[path]
            }
            .distinctUntilChanged()
    }
        .collectAsState(initial = null)

    val isUnreadable by remember(charts, path) {
        charts
            .state
            .map {
                path in it.unreadable
            }
            .distinctUntilChanged()
    }
        .collectAsState(initial = false)

    val actions = remember(charts, path) { actionsOf(charts = charts, path = path) }

    chart?.let {
        ChartEditor(chart = it, actions = actions, description = path.chartName)
        return
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (isUnreadable) {
            Text(
                text = stringResource(resource = Res.string.charts_unreadable),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            NotekeaProgressIndicator(label = stringResource(resource = Res.string.charts_loading))
        }
    }
}

private fun cardActionsOf(charts: ChartsViewModel) = ChartCardActions(
    onOpen = { charts.onIntent(intent = ChartsIntent.OnOpen(path = it)) },
    onRename = { charts.onIntent(intent = ChartsIntent.OnRenameRequest(path = it)) },
    onDuplicate = { path, copy ->
        charts.onIntent(intent = ChartsIntent.OnDuplicate(path = path, suffix = copy))
    },
    onReveal = { charts.onIntent(intent = ChartsIntent.OnReveal(path = it)) },
    onDelete = { charts.onIntent(intent = ChartsIntent.OnDeleteRequest(path = it)) }
)

private fun actionsOf(charts: ChartsViewModel, path: RelativePath) = ChartEditorActions(
    onEdit = { charts.onIntent(intent = ChartsIntent.OnEdit(path = path, edit = it)) },
    onUndo = { charts.onIntent(intent = ChartsIntent.OnUndo(path = path)) },
    onRedo = { charts.onIntent(intent = ChartsIntent.OnRedo(path = path)) },
    onDragEnd = { charts.onIntent(intent = ChartsIntent.OnDragEnd(path = path)) }
)

/** The chart at [path] as a note shows it: the open one's as it is being edited, else as its file has it. */
@Composable
internal fun EmbeddedChart(path: RelativePath, vaultPath: String, modifier: Modifier) {
    val charts = chartsOf(vaultPath = vaultPath)

    val chart by remember(charts, path) {
        charts
            .state
            .map {
                it.open[path] ?: it.embedded[path]
            }
            .distinctUntilChanged()
    }.collectAsState(initial = null)

    LaunchedEffect(charts, path) { charts.onIntent(intent = ChartsIntent.OnEmbed(path = path)) }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        chart?.let {
            ChartPicture(
                chart = it,
                description = path.chartName,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * What the charts follow while the vault is open: its `.canvas` files, whether the list shows and which charts are
 * open in a pane; a chart to open goes to a tab.
 */
@Composable
internal fun FollowCharts(viewModels: WorkspaceViewModels, state: VaultTreeState) {
    val charts = chartsOf(vaultPath = state.vaultPath)
    val tabs by viewModels.workspace.state.collectAsState()
    val shown = tabs.workspace.panes.mapNotNull { it.activePath }
    val isListShown = Workspace.CHARTS in shown
    val open = shown.filter { it.isChart }.toSet()

    LaunchedEffect(charts, state.tree.attachments) {
        val files = ChartsIntent.OnFilesChange(attachments = state.tree.attachments.keys)
        charts.onIntent(intent = files)
    }

    LaunchedEffect(charts, state.tree.notes) {
        charts.onIntent(intent = ChartsIntent.OnNotesChange(notes = state.tree.notes.values))
    }

    LaunchedEffect(charts, isListShown, open) {
        charts.onIntent(intent = ChartsIntent.OnShownChange(isListShown = isListShown, open = open))
    }

    LaunchedEffect(charts) {
        charts.effects.collect { effect ->
            when (effect) {
                is ChartsEffect.OpenChart -> {
                    val open = WorkspaceIntent.OnOpen(path = effect.path)
                    viewModels.workspace.onIntent(intent = open)
                }

                // Already checked in the Charts tab: the tree renames it at once, and the links to it follow.
                is ChartsEffect.Rename -> {
                    val tree = viewModels.tree
                    tree.onIntent(intent = VaultTreeIntent.OnRenameRequest(path = effect.path))
                    tree.onIntent(intent = VaultTreeIntent.OnRenameTextChange(text = effect.name))
                    tree.onIntent(intent = VaultTreeIntent.OnRenameConfirm)
                }

                is ChartsEffect.Reveal -> {
                    val reveal = VaultTreeIntent.OnRevealInTree(path = effect.path)
                    viewModels.tree.onIntent(intent = reveal)
                }

                // Already confirmed in the Charts tab: the tree trashes it at once, as its own Delete does.
                is ChartsEffect.MoveToTrash -> {
                    val request = VaultTreeIntent.OnDeleteRequest(path = effect.path)
                    viewModels.tree.onIntent(intent = request)
                    viewModels.tree.onIntent(intent = VaultTreeIntent.OnDeleteConfirm)
                }
            }
        }
    }
}

@Preview
@Composable
private fun ChartsTabPreview() {
    NotekeaPreviewThemes {
        ChartsContent(
            state = ChartsState(isLoading = false),
            onCreate = {},
            onFind = {},
            actions = ChartCardActions()
        )
    }
}

// The vault's charts, the window's own view model.
@Composable
private fun chartsOf(vaultPath: String): ChartsViewModel = koinViewModel(
    key = vaultViewModelKey<ChartsViewModel>(vaultPath = vaultPath)
) { parametersOf(vaultPath) }

@Preview
@Composable
private fun ChartTabPreview() {
    NotekeaPreviewThemes {
        ChartEditor(
            chart = ChartSamples.ORDERS,
            actions = ChartEditorActions(onEdit = {}),
            description = "Orders"
        )
    }
}

@Preview
@Composable
private fun EmbeddedChartPreview() {
    NotekeaPreviewThemes {
        ChartPicture(
            chart = ChartSamples.ORDERS,
            description = "Orders",
            modifier = Modifier.fillMaxSize()
        )
    }
}
