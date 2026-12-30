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
import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.feedback.ErrorBanner
import app.notekea.core.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.designsystem.platform.KeepBeforeWindowClose
import app.notekea.core.designsystem.platform.LocalPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.ui.notes.ChartNameDialog
import app.notekea.core.ui.notes.notesErrorMessage
import app.notekea.feature.charts.presentation.ChartsEffect
import app.notekea.feature.charts.presentation.ChartsIntent
import app.notekea.feature.charts.presentation.ChartsState
import app.notekea.feature.charts.presentation.ChartsViewModel
import app.notekea.feature.charts.presentation.view.ChartCardActions
import app.notekea.feature.charts.presentation.view.ChartDeleteDialog
import app.notekea.feature.charts.presentation.view.ChartEditor
import app.notekea.feature.charts.presentation.view.ChartEditorActions
import app.notekea.feature.charts.presentation.view.ChartPicture
import app.notekea.feature.charts.presentation.view.ChartsContent
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import app.notekea.feature.tree.presentation.model.VaultTreeState
import app.notekea.resources.Res
import app.notekea.resources.charts_loading
import app.notekea.resources.charts_unreadable
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.vaultViewModelKey
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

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

    Box(Modifier.fillMaxSize(), Alignment.Center) {
        if (isUnreadable) {
            NotekeaMutedText(stringResource(Res.string.charts_unreadable), style = MaterialTheme.typography.bodyMedium)
        } else {
            NotekeaProgressIndicator(stringResource(Res.string.charts_loading))
        }
    }
}

@Composable
private fun <T> partOf(charts: ChartsViewModel, path: RelativePath, part: (ChartsState) -> T): T {
    val parts = remember(charts, path) {
        charts.state.map { part(it) }.distinctUntilChanged()
    }

    val shown by parts.collectAsState(part(charts.state.value))
    return shown
}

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

@Composable
internal fun FollowCharts(viewModels: WorkspaceViewModels, state: VaultTreeState) {
    val charts = viewModels.charts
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

                is ChartsEffect.MoveToTrash -> {
                    val delete = VaultTreeIntent.OnDelete(effect.path)
                    viewModels.tree.onIntent(delete)
                }
            }
        }
    }
}

@Composable
private fun chartsOf(vaultPath: String): ChartsViewModel = koinViewModel(
    key = vaultViewModelKey<ChartsViewModel>(vaultPath)
) { parametersOf(vaultPath) }
