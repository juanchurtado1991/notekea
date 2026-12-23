package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import app.notekea.core.presentation.platform.KeepBeforeWindowClose
import app.notekea.core.presentation.platform.LocalWindowDialogs
import app.notekea.core.presentation.platform.WindowDialog
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.view.LocalQueryBlock
import app.notekea.query.domain.QueryResult
import app.notekea.query.domain.VaultQuery
import app.notekea.query.presentation.QueryBlock
import app.notekea.query.presentation.model.QueryEffect
import app.notekea.query.presentation.model.QueryIntent
import app.notekea.query.presentation.model.QueryNotice
import app.notekea.query.presentation.viewmodel.QueryViewModel
import app.notekea.search.presentation.index.SearchIndexViewModel
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.VaultTreeState
import kotlinx.coroutines.CompletableDeferred

/** What the vault's tools follow: the graph, queries and tasks. */
@Composable
internal fun FollowTools(
    viewModels: WorkspaceViewModels,
    state: VaultTreeState,
    searchIndex: SearchIndexViewModel
) {
    FollowQuery(viewModels, state)
    FollowTasks(viewModels, state)
    FollowStudy(viewModels, state)
    FollowCharts(viewModels, state)
    FollowGraph(viewModels, state, searchIndex)
}

/**
 * What queries follow while the vault is open: its notes and whether their tab shows, as they run only then. A note a
 * table wrote reaches the editor that has it open.
 */
@Composable
private fun FollowQuery(viewModels: WorkspaceViewModels, state: VaultTreeState) {
    val dialogs = LocalWindowDialogs.current

    FollowTool(
        viewModels.query,
        state.tree.notes,
        viewModels.isShown(Workspace.QUERY),
        { QueryIntent.OnNotesChange(state.tree.notes.values) },
        QueryIntent::OnShownChange
    ) { effect ->
        when (effect) {
            is QueryEffect.OpenNote -> {
                viewModels.openNote(
                    effect.path,
                    EditorIntent.OnFocusRequest(effect.path)
                )
            }

            QueryEffect.OpenModelSettings -> {
                dialogs.show(WindowDialog.AI_MODEL)
            }

            is QueryEffect.NoteRewritten -> {
                viewModels.noteRewritten(effect.path)
            }
        }
    }
}

/**
 * What the notes' query blocks follow, for [content]: each runs against the notes [query] knows. The window closing
 * waits for what the tables, cards and rules in [content] write.
 */
@Composable
internal fun FollowQueryBlocks(query: QueryViewModel, content: @Composable () -> Unit) {
    // Registered before the fields', so it runs after them: what they commit is written.
    KeepBeforeWindowClose {
        val done = CompletableDeferred<Unit>()
        query.onIntent(QueryIntent.OnFlushRequest(done))
        done.await()
        true
    }

    val found = remember(query) { mutableMapOf<VaultQuery, QueryResult>() }

    val block: @Composable (String, String) -> Unit = remember(query) {
        { text, source ->
            val queryState by query.state.collectAsState()

            QueryBlock(
                text,
                source,
                queryState.notesVersion,
                query::resultOf,
                query::onIntent,
                queryState.notice.takeIf {
                    it is QueryNotice.WriteFailed
                },
                found = found
            )
        }
    }

    CompositionLocalProvider(LocalQueryBlock provides block, content)
}
