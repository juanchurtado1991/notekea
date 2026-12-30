package app.notekea.feature.meetings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.NotekeaIconButton
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.feedback.NotekeaProgressBar
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.ui.text.formatBytes
import app.notekea.core.ui.text.readableMoment
import app.notekea.feature.meetings.domain.Meeting
import app.notekea.feature.meetings.domain.MeetingText
import app.notekea.feature.meetings.domain.WritingStep
import app.notekea.resources.Res
import app.notekea.resources.meetings_delete
import app.notekea.resources.meetings_error_kept
import app.notekea.resources.meetings_open_note
import app.notekea.resources.meetings_other_vault
import app.notekea.resources.meetings_paused
import app.notekea.resources.meetings_row_detail
import app.notekea.resources.meetings_try_again
import app.notekea.resources.meetings_waiting
import app.notekea.resources.meetings_write
import app.notekea.resources.meetings_writing
import app.notekea.resources.meetings_writing_cancel
import org.jetbrains.compose.resources.stringResource

private const val PERCENT = 100
private const val PROGRESS_WIDTH_DP = 120

@Composable
internal fun MeetingRowView(
    row: MeetingRow,
    state: MeetingsState,
    onIntent: (MeetingsIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val meeting = row.meeting
    val step = state.steps[meeting.id]

    Row(
        modifier.fillMaxWidth().padding(NotekeaDimensions.SpacingM, NotekeaDimensions.SpacingS),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(readableMoment(row.startedAt), style = MaterialTheme.typography.bodyMedium)
            NotekeaMutedText(detailOf(meeting, state.vaultPath))

            if (step is WritingStep.Failed) {
                Text(
                    stringResource(Res.string.meetings_error_kept, meetingErrorText(step.error)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        if (step is WritingStep.Writing) {
            Writing(step, { onIntent(MeetingsIntent.OnWritingCancel(meeting.id)) })
        } else {
            NoteButton(meeting, state, onIntent)

            NotekeaIconButton(
                NotekeaIcons.Delete,
                stringResource(Res.string.meetings_delete),
                { onIntent(MeetingsIntent.OnDeleteAsk(MeetingsQuestion.DeleteMeeting(meeting.id))) }
            )
        }
    }
}

@Composable
private fun detailOf(meeting: Meeting, vaultPath: String): String {
    val length = MeetingText.timeOf(meeting.length.inWholeSeconds.toInt())
    val detail = stringResource(Res.string.meetings_row_detail, length, formatBytes(meeting.sizeBytes))
    if (meeting.vaultPath == vaultPath) return detail
    return stringResource(Res.string.meetings_other_vault, detail, meeting.vaultName)
}

@Composable
private fun NoteButton(meeting: Meeting, state: MeetingsState, onIntent: (MeetingsIntent) -> Unit) {
    val isFailed = state.steps[meeting.id] is WritingStep.Failed

    // What another vault has is known there, so here only what was never written is offered.
    if (meeting.note != null && meeting.vaultPath != state.vaultPath) return

    val note = state.noteOf(meeting)

    val (text, intent) = when {
        note != null -> Res.string.meetings_open_note to MeetingsIntent.OnNoteOpen(note)
        isFailed -> Res.string.meetings_try_again to MeetingsIntent.OnWrite(meeting.id)
        else -> Res.string.meetings_write to MeetingsIntent.OnWrite(meeting.id)
    }

    NotekeaButton(stringResource(text), { onIntent(intent) }, style = NotekeaButtonStyle.SECONDARY)
}

@Composable
private fun Writing(step: WritingStep.Writing, onCancel: () -> Unit) {
    val text = when {
        step.isPaused -> stringResource(Res.string.meetings_paused)
        step.total == 0 -> stringResource(Res.string.meetings_waiting)
        else -> stringResource(Res.string.meetings_writing, (step.fraction * PERCENT).toInt())
    }

    NotekeaProgressBar(text, step.fraction.takeIf { step.total > 0 }, Modifier.width(PROGRESS_WIDTH_DP.dp))
    NotekeaMutedText(text)
    NotekeaButton(stringResource(Res.string.meetings_writing_cancel), onCancel, style = NotekeaButtonStyle.TEXT)
}
