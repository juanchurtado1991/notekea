package app.notekea.shell.presentation.workspace

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.notekea.core.designsystem.components.layout.NotekeaStatusLabel
import app.notekea.core.designsystem.components.layout.NotekeaStatusSeparator
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.feature.meetings.domain.MeetingText
import app.notekea.resources.Res
import app.notekea.resources.status_recording
import app.notekea.resources.status_recording_tooltip
import app.notekea.shell.domain.Workspace
import org.jetbrains.compose.resources.stringResource

/** Seen from any tab: nobody should forget that a meeting is being recorded. */
@Composable
internal fun RecordingFact(viewModels: WorkspaceViewModels) {
    val meetings by viewModels.meetings.state.collectAsState()
    val session = meetings.session ?: return

    NotekeaStatusLabel(
        stringResource(Res.string.status_recording, MeetingText.timeOf(session.elapsed.inWholeSeconds.toInt())),
        icon = NotekeaIcons.Microphone,
        iconTint = MaterialTheme.colorScheme.error,
        tooltip = stringResource(Res.string.status_recording_tooltip),
        onClick = { viewModels.workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.MEETINGS)) }
    )

    NotekeaStatusSeparator()
}
