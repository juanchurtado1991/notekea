package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import app.notekea.core.designsystem.platform.KeepBeforeWindowClose
import app.notekea.core.ui.window.LocalWindowDialogs
import app.notekea.core.ui.window.WindowDialog
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.view.LocalQueryBlock
import app.notekea.feature.query.domain.QueryResult
import app.notekea.feature.query.domain.VaultQuery
import app.notekea.feature.query.presentation.QueryBlock
import app.notekea.feature.query.presentation.model.QueryEffect
import app.notekea.feature.query.presentation.model.QueryIntent
import app.notekea.feature.query.presentation.model.QueryNotice
import app.notekea.feature.query.presentation.viewmodel.QueryViewModel
import app.notekea.feature.search.presentation.index.SearchIndexViewModel
import app.notekea.feature.tree.presentation.model.VaultTreeState
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import kotlinx.coroutines.CompletableDeferred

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
    FollowMeetings(viewModels, state)
    FollowGraph(viewModels, state, searchIndex)
}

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
                viewModels.openNote(effect.path, EditorIntent.OnFocusRequest(effect.path))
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
