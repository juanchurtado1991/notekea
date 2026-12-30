package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.notekea.core.common.files.RelativePath
import app.notekea.core.platform.domain.graphShortcut
import app.notekea.core.ui.shortcuts.WindowShortcut
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.graph.presentation.model.GraphEffect
import app.notekea.feature.graph.presentation.model.GraphIntent
import app.notekea.feature.search.presentation.index.SearchIndexViewModel
import app.notekea.feature.tree.presentation.model.VaultTreeState
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModels

@Composable
internal fun FollowGraph(
    viewModels: WorkspaceViewModels,
    state: VaultTreeState,
    searchIndex: SearchIndexViewModel
) {
    val graph = viewModels.graph
    val index by searchIndex.state.collectAsState()

    val isShown = viewModels.isShown(Workspace.GRAPH)

    FollowTool(
        graph,
        state.tree.notes,
        isShown,
        { GraphIntent.OnNotesChange(state.tree.notes.values) },
        GraphIntent::OnShownChange
    ) { effect ->
        when (effect) {
            is GraphEffect.OpenNote -> {
                viewModels.openNote(effect.path, EditorIntent.OnFocusRequest(effect.path))
            }

            is GraphEffect.NoteRewritten -> {
                viewModels.noteRewritten(effect.path)
            }
        }
    }

    LaunchedEffect(graph, index.isReady) {
        graph.onIntent(GraphIntent.OnIndexChange(index.isReady))
    }

    LaunchedEffect(graph, isShown) {
        if (isShown && graph.state.value.hasNoNote) openAroundNote(viewModels)
    }

    WindowShortcut(state.platformConventions.graphShortcut) {
        openGraph(viewModels)
    }
}

internal fun openGraph(viewModels: WorkspaceViewModels) {
    val workspace = viewModels.workspace
    val isGraphActive = workspace.state.value.workspace.activePath == Workspace.GRAPH
    val isNoteNeeded = !isGraphActive || viewModels.graph.state.value.hasNoNote
    if (isNoteNeeded) openAroundNote(viewModels)
    workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.GRAPH))
}

internal fun openGraphAround(viewModels: WorkspaceViewModels, note: RelativePath) {
    viewModels.graph.onIntent(GraphIntent.OnOpen(note))
    viewModels.workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.GRAPH))
}

private fun openAroundNote(viewModels: WorkspaceViewModels) {
    val note = viewModels.workspace.state.value.noteShown
    viewModels.graph.onIntent(GraphIntent.OnOpen(note))
}
