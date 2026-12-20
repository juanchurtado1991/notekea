package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tasks.presentation.TasksEffect
import app.notekea.tasks.presentation.TasksIntent
import app.notekea.tree.presentation.model.VaultTreeState

/**
 * What the Tasks tab follows while the vault is open: its notes and whether the tab shows, as it runs only then. A task
 * chosen opens its note with the task selected, and a note a task wrote reaches the editor that has it open.
 */
@Composable
internal fun FollowTasks(viewModels: WorkspaceViewModels, state: VaultTreeState) {
    val tasks = viewModels.tasks

    val isShown = viewModels.isShown(tool = Workspace.TASKS)

    LaunchedEffect(tasks, state.tree.notes) {
        tasks.onIntent(intent = TasksIntent.OnNotesChange(notes = state.tree.notes.values))
    }

    LaunchedEffect(tasks, isShown) {
        tasks.onIntent(intent = TasksIntent.OnShownChange(isShown = isShown))
    }

    LaunchedEffect(tasks) {
        tasks.effects.collect { effect ->
            when (effect) {
                is TasksEffect.OpenNote -> {
                    viewModels.openNote(
                        path = effect.path,
                        intent = EditorIntent.OnRevealRequest(
                            path = effect.path,
                            range = effect.range
                        )
                    )
                }

                is TasksEffect.NoteRewritten -> {
                    viewModels.noteRewritten(path = effect.path, original = effect.original)
                }
            }
        }
    }
}
