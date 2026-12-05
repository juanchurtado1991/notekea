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
import app.notekea.charts.presentation.view.ChartEditor
import app.notekea.charts.presentation.view.ChartEditorActions
import app.notekea.charts.presentation.view.ChartPicture
import app.notekea.charts.presentation.view.ChartSamples
import app.notekea.charts.presentation.view.ChartsContent
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.resources.Res
import app.notekea.resources.charts_loading
import app.notekea.resources.charts_unreadable
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.vaultViewModelKey
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.VaultTreeState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The Charts tab: the vault's charts, New chart, each opening in its own tab. */
@Composable
internal fun ChartsTab(vaultPath: String) {
    val charts = chartsOf(vaultPath = vaultPath)
    val state by charts.state.collectAsState()

    ChartsContent(
        state = state,
        onCreate = { charts.onIntent(intent = ChartsIntent.OnCreate) },
        onOpen = { charts.onIntent(intent = ChartsIntent.OnOpen(path = it)) }
    )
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
        val files = state.tree.attachments.keys.filter { it.isChart }
        charts.onIntent(intent = ChartsIntent.OnFilesChange(paths = files))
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
            }
        }
    }
}

@Preview
@Composable
private fun ChartsTabPreview() {
    NotekeaPreviewThemes {
        ChartsContent(state = ChartsState(isLoading = false), onCreate = {}, onOpen = {})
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
