package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.notekea.feature.meetings.presentation.MeetingsEffect
import app.notekea.feature.meetings.presentation.MeetingsIntent
import app.notekea.feature.tree.presentation.model.VaultTreeState
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModels

@Composable
internal fun FollowMeetings(viewModels: WorkspaceViewModels, state: VaultTreeState) {
    val notes = state.tree.notes

    LaunchedEffect(viewModels.meetings, notes) {
        viewModels.meetings.onIntent(MeetingsIntent.OnNotesChange(notes.keys))
    }

    LaunchedEffect(viewModels.meetings) {
        viewModels.meetings.effects.collect { effect ->
            when (effect) {
                is MeetingsEffect.OpenNote -> {
                    viewModels.workspace.onIntent(WorkspaceIntent.OnOpen(effect.note))
                }
            }
        }
    }
}
