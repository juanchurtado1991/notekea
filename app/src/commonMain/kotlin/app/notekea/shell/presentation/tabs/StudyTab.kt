package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.cards.presentation.StudyContent
import app.notekea.cards.presentation.StudyEffect
import app.notekea.cards.presentation.StudyIntent
import app.notekea.cards.presentation.StudyState
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.VaultTreeState

/**
 * What the Study tab follows while the vault is open: its notes, and whether the tab shows, to read the cards again
 * then. A card scheduled in a note reaches the editor that has it open.
 */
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

@Preview
@Composable
private fun FollowStudyPreview() {
    NotekeaPreviewThemes { StudyContent(StudyState(false), {}) }
}
