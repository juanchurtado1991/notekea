package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tasks.presentation.TasksEffect
import app.notekea.tasks.presentation.TasksIntent
import app.notekea.tree.presentation.model.VaultTreeState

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
