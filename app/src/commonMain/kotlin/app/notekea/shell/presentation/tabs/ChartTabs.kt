package app.notekea.shell.presentation.tabs

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import app.notekea.charts.presentation.view.ChartCardActions
import app.notekea.charts.presentation.view.ChartDeleteDialog
import app.notekea.charts.presentation.view.ChartEditor
import app.notekea.charts.presentation.view.ChartEditorActions
import app.notekea.charts.presentation.view.ChartPicture
import app.notekea.charts.presentation.view.ChartSamples
import app.notekea.charts.presentation.view.ChartsContent
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.presentation.ChartNameDialog
import app.notekea.core.notes.presentation.notesErrorMessage
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.feedback.ErrorBanner
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.KeepBeforeWindowClose
import app.notekea.core.presentation.platform.LocalPlatformConventions
import app.notekea.resources.Res
import app.notekea.resources.charts_loading
import app.notekea.resources.charts_unreadable
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.vaultViewModelKey
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The Charts tab: the vault's charts, each opening in its own tab; New chart asks for a name, and Delete asks first,
 * naming the notes that show the chart.
 */
@Composable
internal fun ChartsTab(vaultPath: String, platformConventions: PlatformConventions) {
    val charts = chartsOf(vaultPath)
    val state by charts.state.collectAsState()

    val actions = remember(charts) { cardActionsOf(charts) }

    Column(Modifier.fillMaxSize()) {
        SaveError(state.saveError)

        ChartsContent(
            state,
            { charts.onIntent(ChartsIntent.OnCreate) },
            { charts.onIntent(ChartsIntent.OnFindChange(it)) },
            actions,
            Modifier.weight(1f)
        )
    }

    state.renaming?.let {
        ChartNameDialog(
            emptyList(),
            platformConventions,
            { name -> charts.onIntent(ChartsIntent.OnRenameNamed(name)) },
            {},
            { charts.onIntent(ChartsIntent.OnRenameDismiss) },
            state.nameError,
            ChartFile.nameOf(it)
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
            { charts.onIntent(ChartsIntent.OnDeleteConfirm) },
            { charts.onIntent(ChartsIntent.OnDeleteDismiss) }
        )
    }
}

/** A chart in its editor, once read; one that is no JSON Canvas says so. */
@Composable
internal fun ChartTab(path: RelativePath, vaultPath: String) {
    key(path) { ChartPane(path, vaultPath) }
}

@Composable
private fun ChartPane(path: RelativePath, vaultPath: String) {
    val charts = chartsOf(vaultPath)

    val chart = partOf(charts, path) { it.drawn[path] }
    val isUnreadable = partOf(charts, path) { path in it.unreadable }
    val saveError = partOf(charts, path) { it.saveError }
    val actions = remember(charts, path) { actionsOf(charts, path) }

    if (chart != null) {
        Column(Modifier.fillMaxSize()) {
            SaveError(saveError)
            ChartEditor(chart, actions, ChartFile.nameOf(path), Modifier.weight(1f))
        }

        return
    }

    Box(
        Modifier.fillMaxSize(),
        Alignment.Center
    ) {
        if (isUnreadable) {
            NotekeaMutedText(
                stringResource(Res.string.charts_unreadable),
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            NotekeaProgressIndicator(stringResource(Res.string.charts_loading))
        }
    }
}

// One part of the charts' state, about [path]: its reader is drawn again only when that part changes.
@Composable
private fun <T> partOf(charts: ChartsViewModel, path: RelativePath, part: (ChartsState) -> T): T {
    val parts = remember(charts, path) {
        charts.state.map { part(it) }.distinctUntilChanged()
    }

    val shown by parts.collectAsState(part(charts.state.value))
    return shown
}

/** Why the disk refused the last chart written: its change is kept, and written with the next one. */
@Composable
private fun SaveError(error: NotesError?) {
    error?.let {
        ErrorBanner(
            notesErrorMessage(it, LocalPlatformConventions.current),
            Modifier.padding(NotekeaDimensions.SpacingM)
        )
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

/** The chart at [path] as a note shows it: as it is being edited when it is open, else as its file has it. */
@Composable
internal fun EmbeddedChart(path: RelativePath, vaultPath: String, modifier: Modifier) {
    val charts = chartsOf(vaultPath)

    val chart = partOf(charts, path) { it.drawn[path] }

    DisposableEffect(charts, path) {
        charts.onIntent(ChartsIntent.OnEmbedShown(path, true))
        onDispose { charts.onIntent(ChartsIntent.OnEmbedShown(path, false)) }
    }

    Box(modifier, Alignment.Center) {
        chart?.let {
            ChartPicture(
                it,
                ChartFile.nameOf(path),
                Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * What the charts follow while the vault is open: its `.canvas` files, whether the list shows and which charts are open
 * in a pane; a chart to open goes to a tab, and closing waits for the changes not saved yet.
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

    KeepBeforeWindowClose {
        val flushed = CompletableDeferred<Boolean>()
        charts.onIntent(ChartsIntent.OnFlushRequest(flushed))
        flushed.await()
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
                    val rename = VaultTreeIntent.OnRename(effect.path, effect.name)
                    viewModels.tree.onIntent(rename)
                }

                is ChartsEffect.UnsavedKept -> {
                    val kept = VaultTreeIntent.OnUnsavedKept(effect.path, effect.copy)
                    viewModels.tree.onIntent(kept)
                }

                is ChartsEffect.Reveal -> {
                    val reveal = VaultTreeIntent.OnRevealInTree(effect.path)
                    viewModels.tree.onIntent(reveal)
                }

                // Already confirmed in the Charts tab: the tree trashes it at once, as its own Delete does.
                is ChartsEffect.MoveToTrash -> {
                    val delete = VaultTreeIntent.OnDelete(effect.path)
                    viewModels.tree.onIntent(delete)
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
private fun SaveErrorPreview() {
    NotekeaPreviewThemes {
        SaveError(NotesError.OperationFailed("charts/Orders.canvas"))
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
