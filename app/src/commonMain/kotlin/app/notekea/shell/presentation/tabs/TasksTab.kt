package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.tasks.presentation.TasksEffect
import app.notekea.feature.tasks.presentation.TasksIntent
import app.notekea.feature.tree.presentation.model.VaultTreeState
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceViewModels

@Composable
internal fun FollowTasks(viewModels: WorkspaceViewModels, state: VaultTreeState) {
    FollowTool(
        viewModels.tasks,
        state.tree.notes,
        viewModels.isShown(Workspace.TASKS),
        { TasksIntent.OnNotesChange(state.tree.notes.values) },
        TasksIntent::OnShownChange
    ) { effect ->
        when (effect) {
            is TasksEffect.OpenNote -> {
                viewModels.openNote(effect.path, EditorIntent.OnRevealRequest(effect.path, effect.range))
            }

            is TasksEffect.NoteRewritten -> {
                viewModels.noteRewritten(effect.path)
            }
        }
    }
}
