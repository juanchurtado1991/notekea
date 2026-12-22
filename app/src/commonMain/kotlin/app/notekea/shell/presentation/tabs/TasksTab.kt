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

    val isShown = viewModels.isShown(Workspace.TASKS)

    LaunchedEffect(tasks, state.tree.notes) {
        tasks.onIntent(TasksIntent.OnNotesChange(state.tree.notes.values))
    }

    LaunchedEffect(tasks, isShown) {
        tasks.onIntent(TasksIntent.OnShownChange(isShown))
    }

    LaunchedEffect(tasks) {
        tasks.effects.collect { effect ->
            when (effect) {
                is TasksEffect.OpenNote -> {
                    viewModels.openNote(
                        effect.path,
                        EditorIntent.OnRevealRequest(
                            effect.path,
                            effect.range
                        )
                    )
                }

                is TasksEffect.NoteRewritten -> {
                    viewModels.noteRewritten(effect.path, effect.original)
                }
            }
        }
    }
}
