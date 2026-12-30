package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import app.notekea.cards.presentation.StudyEffect
import app.notekea.cards.presentation.StudyIntent
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.VaultTreeState

@Composable
internal fun FollowStudy(viewModels: WorkspaceViewModels, state: VaultTreeState) {
    FollowTool(
        viewModels.study,
        state.tree.notes,
        viewModels.isShown(Workspace.STUDY),
        { StudyIntent.OnNotesChange(state.tree.notes.values) },
        StudyIntent::OnShownChange
    ) { effect ->
        when (effect) {
            is StudyEffect.OpenNote -> {
                viewModels.workspace.onIntent(WorkspaceIntent.OnOpen(effect.path))
            }

            is StudyEffect.NoteRewritten -> {
                viewModels.noteRewritten(effect.path)
            }
        }
    }
}
