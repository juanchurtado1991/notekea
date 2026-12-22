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
    val charts = chartsOf(vaultPath)
    val state by charts.state.collectAsState()

    val actions = remember(charts) { cardActionsOf(charts) }

    ChartsContent(
        state,
        { charts.onIntent(ChartsIntent.OnCreate) },
        { charts.onIntent(ChartsIntent.OnFindChange(it)) },
        actions
    )

    state.renaming?.let {
        ChartNameDialog(
            emptyList(),
            platformConventions,
            { name -> charts.onIntent(ChartsIntent.OnRenameNamed(name)) },
            {},
            { charts.onIntent(ChartsIntent.OnRenameDismiss) },
            state.nameError,
            it.chartName
        )
    }

    if (state.isNaming) {
        ChartNameDialog(
            emptyList(),
            error = state.nameError,
            platformConventions = platformConventions,
            onName = { charts.onIntent(ChartsIntent.OnCreateNamed(it)) },
            onPick = {},
            onDismiss = { charts.onIntent(ChartsIntent.OnNameDismiss) }
        )
    }

    state.deleting?.let {
        ChartDeleteDialog(
            it,
            platformConventions,
            { charts.onIntent(ChartsIntent.OnDeleteConfirm) },
            { charts.onIntent(ChartsIntent.OnDeleteDismiss) }
        )
    }
}

/** A chart in its editor, once read; one that is no JSON Canvas says so. Another chart is another editor. */
@Composable
internal fun ChartTab(path: RelativePath, vaultPath: String) {
    key(path) { ChartPane(path, vaultPath) }
}

@Composable
private fun ChartPane(path: RelativePath, vaultPath: String) {
    val charts = chartsOf(vaultPath)

    val chart by remember(charts, path) {
        charts
            .state
            .map {
                it.open[path]
            }.distinctUntilChanged()
    }.collectAsState(null)

    val isUnreadable by remember(charts, path) {
        charts
            .state
            .map {
                path in it.unreadable
            }.distinctUntilChanged()
    }.collectAsState(false)

    val actions = remember(charts, path) { actionsOf(charts, path) }

    chart?.let {
        ChartEditor(it, actions, path.chartName)
        return
    }

    Box(
        Modifier.fillMaxSize(),
        Alignment.Center
    ) {
        if (isUnreadable) {
            Text(
                stringResource(Res.string.charts_unreadable),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            NotekeaProgressIndicator(stringResource(Res.string.charts_loading))
        }
    }
}

private fun cardActionsOf(charts: ChartsViewModel) = ChartCardActions(
    { charts.onIntent(ChartsIntent.OnOpen(it)) },
    { charts.onIntent(ChartsIntent.OnRenameRequest(it)) },
    { path, copy ->
        charts.onIntent(ChartsIntent.OnDuplicate(path, copy))
    },
    { charts.onIntent(ChartsIntent.OnReveal(it)) },
    { charts.onIntent(ChartsIntent.OnDeleteRequest(it)) }
)

private fun actionsOf(charts: ChartsViewModel, path: RelativePath) = ChartEditorActions(
    { charts.onIntent(ChartsIntent.OnEdit(path, it)) },
    { charts.onIntent(ChartsIntent.OnUndo(path)) },
    { charts.onIntent(ChartsIntent.OnRedo(path)) },
    { charts.onIntent(ChartsIntent.OnDragEnd(path)) }
)

/** The chart at [path] as a note shows it: the open one's as it is being edited, else as its file has it. */
@Composable
internal fun EmbeddedChart(path: RelativePath, vaultPath: String, modifier: Modifier) {
    val charts = chartsOf(vaultPath)

    val chart by remember(charts, path) {
        charts
            .state
            .map {
                it.open[path] ?: it.embedded[path]
            }.distinctUntilChanged()
    }.collectAsState(null)

    LaunchedEffect(charts, path) { charts.onIntent(ChartsIntent.OnEmbed(path)) }

    Box(modifier, Alignment.Center) {
        chart?.let {
            ChartPicture(
                it,
                path.chartName,
                Modifier.fillMaxSize()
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
    val charts = chartsOf(state.vaultPath)
    val tabs by viewModels.workspace.state.collectAsState()
    val shown = tabs.workspace.panes.mapNotNull { it.activePath }
    val isListShown = Workspace.CHARTS in shown
    val open = shown.filter { it.isChart }.toSet()

    LaunchedEffect(charts, state.tree.attachments) {
        val files = ChartsIntent.OnFilesChange(state.tree.attachments.keys)
        charts.onIntent(files)
    }

    LaunchedEffect(charts, state.tree.notes) {
        charts.onIntent(ChartsIntent.OnNotesChange(state.tree.notes.values))
    }

    LaunchedEffect(charts, isListShown, open) {
        charts.onIntent(ChartsIntent.OnShownChange(isListShown, open))
    }

    LaunchedEffect(charts) {
        charts.effects.collect { effect ->
            when (effect) {
                is ChartsEffect.OpenChart -> {
                    val open = WorkspaceIntent.OnOpen(effect.path)
                    viewModels.workspace.onIntent(open)
                }

                // Already checked in the Charts tab: the tree renames it at once, and the links to it follow.
                is ChartsEffect.Rename -> {
                    val tree = viewModels.tree
                    tree.onIntent(VaultTreeIntent.OnRenameRequest(effect.path))
                    tree.onIntent(VaultTreeIntent.OnRenameTextChange(effect.name))
                    tree.onIntent(VaultTreeIntent.OnRenameConfirm)
                }

                is ChartsEffect.Reveal -> {
                    val reveal = VaultTreeIntent.OnRevealInTree(effect.path)
                    viewModels.tree.onIntent(reveal)
                }

                // Already confirmed in the Charts tab: the tree trashes it at once, as its own Delete does.
                is ChartsEffect.MoveToTrash -> {
                    val request = VaultTreeIntent.OnDeleteRequest(effect.path)
                    viewModels.tree.onIntent(request)
                    viewModels.tree.onIntent(VaultTreeIntent.OnDeleteConfirm)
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
            ChartsState(isLoading = false),
            {},
            {},
            ChartCardActions()
        )
    }
}

// The vault's charts, the window's own view model.
@Composable
private fun chartsOf(vaultPath: String): ChartsViewModel = koinViewModel(
    key = vaultViewModelKey<ChartsViewModel>(vaultPath)
) { parametersOf(vaultPath) }

@Preview
@Composable
private fun ChartTabPreview() {
    NotekeaPreviewThemes {
        ChartEditor(
            ChartSamples.ORDERS,
            ChartEditorActions({}),
            "Orders"
        )
    }
}

@Preview
@Composable
private fun EmbeddedChartPreview() {
    NotekeaPreviewThemes {
        ChartPicture(
            ChartSamples.ORDERS,
            "Orders",
            Modifier.fillMaxSize()
        )
    }
}
