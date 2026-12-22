package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.platform.domain.graphShortcut
import app.notekea.core.presentation.platform.WindowShortcut
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.graph.presentation.model.GraphEffect
import app.notekea.graph.presentation.model.GraphIntent
import app.notekea.search.presentation.index.SearchIndexViewModel
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.VaultTreeState

/**
 * What the graph follows while the vault is open: its notes, its index and whether its tab shows, as it works only
 * then. `Mod+G` opens it, a note chosen on it opens in a tab with the keyboard in its text, and a note it wrote reaches
 * the editor that has it open. A tab with no note, as one restored at launch, takes the note being read beside it.
 */
@Composable
internal fun FollowGraph(
    viewModels: WorkspaceViewModels,
    state: VaultTreeState,
    searchIndex: SearchIndexViewModel
) {
    val graph = viewModels.graph
    val index by searchIndex.state.collectAsState()
    val isIndexReady = !index.isRunning && index.readyNotes != null

    val isShown = viewModels.isShown(Workspace.GRAPH)

    LaunchedEffect(graph, state.tree.notes) {
        graph.onIntent(GraphIntent.OnNotesChange(state.tree.notes.values))
    }

    LaunchedEffect(graph, isIndexReady) {
        graph.onIntent(GraphIntent.OnIndexChange(isIndexReady))
    }

    LaunchedEffect(graph, isShown) {
        graph.onIntent(GraphIntent.OnShownChange(isShown))
        if (isShown && graph.state.value.hasNoNote) openAroundNote(viewModels)
    }

    LaunchedEffect(graph) {
        graph.effects.collect { effect ->
            when (effect) {
                is GraphEffect.OpenNote -> {
                    viewModels.openNote(
                        effect.path,
                        EditorIntent.OnFocusRequest(effect.path)
                    )
                }

                is GraphEffect.NoteRewritten -> {
                    viewModels.noteRewritten(effect.path, effect.original)
                }
            }
        }
    }

    WindowShortcut(state.platformConventions.graphShortcut) {
        openGraph(viewModels)
    }
}

/** Opens the graph's tab, around the note being read, in either pane; with none, it asks for one. */
internal fun openGraph(viewModels: WorkspaceViewModels) {
    val workspace = viewModels.workspace
    val isGraphActive = workspace.state.value.workspace.activePath == Workspace.GRAPH
    val isNoteNeeded = !isGraphActive || viewModels.graph.state.value.hasNoNote
    if (isNoteNeeded) openAroundNote(viewModels)
    workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.GRAPH))
}

/** Opens the graph's tab around [note], whatever is being read (a note's "Open graph"). */
internal fun openGraphAround(viewModels: WorkspaceViewModels, note: RelativePath) {
    viewModels.graph.onIntent(GraphIntent.OnOpen(note))
    viewModels.workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.GRAPH))
}

private fun openAroundNote(viewModels: WorkspaceViewModels) {
    val note = viewModels.workspace.state.value.noteShown
    viewModels.graph.onIntent(GraphIntent.OnOpen(note))
}
