package app.notekea.feature.meetings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.NotekeaCard
import app.notekea.core.designsystem.components.NotekeaConfirmDialog
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.feedback.ErrorBanner
import app.notekea.core.designsystem.components.layout.NotekeaLazyScrollArea
import app.notekea.core.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.ui.text.formatBytes
import app.notekea.resources.Res
import app.notekea.resources.meetings_cancel
import app.notekea.resources.meetings_delete
import app.notekea.resources.meetings_delete_message
import app.notekea.resources.meetings_delete_model_message
import app.notekea.resources.meetings_delete_model_title
import app.notekea.resources.meetings_delete_title
import app.notekea.resources.meetings_model_delete
import app.notekea.resources.meetings_model_here
import app.notekea.resources.meetings_recordings
import app.notekea.resources.meetings_title
import org.jetbrains.compose.resources.stringResource

private const val MAX_WIDTH_DP = 620

@Composable
fun MeetingsContent(state: MeetingsState, onIntent: (MeetingsIntent) -> Unit, modifier: Modifier = Modifier) {
    val scroll = rememberLazyListState()
    val rows = state.rows.filter { it.meeting.id != state.session?.meeting?.id }
    val width = Modifier.widthIn(max = MAX_WIDTH_DP.dp).fillMaxWidth()

    NotekeaLazyScrollArea(scroll, modifier) {
        LazyColumn(
            Modifier.fillMaxSize(),
            scroll,
            PaddingValues(NotekeaDimensions.SpacingXl),
            verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingL),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Text(stringResource(Res.string.meetings_title), width, style = MaterialTheme.typography.titleLarge)
            }

            state.error?.let { error ->
                item { ErrorBanner(meetingErrorText(error), width, { onIntent(MeetingsIntent.OnErrorDismiss) }) }
            }

            item { RecordingCard(state, onIntent, width) }

            if (rows.isNotEmpty()) {
                item {
                    Text(
                        stringResource(Res.string.meetings_recordings),
                        width,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            items(rows, { it.meeting.id }) { row ->
                NotekeaCard(width) {
                    MeetingRowView(row, state, onIntent)
                }
            }

            if (state.model.isInstalled == true) item { InstalledModel(state, onIntent, width) }
        }
    }

    state.asked?.let { Confirm(it, state, onIntent) }
}

@Composable
private fun InstalledModel(state: MeetingsState, onIntent: (MeetingsIntent) -> Unit, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        NotekeaMutedText(
            stringResource(Res.string.meetings_model_here, formatBytes(state.model.downloadBytes)),
            Modifier.weight(1f)
        )

        NotekeaButton(
            stringResource(Res.string.meetings_model_delete),
            { onIntent(MeetingsIntent.OnDeleteAsk(MeetingsQuestion.DeleteModel)) },
            style = NotekeaButtonStyle.TEXT,
            enabled = !state.isWriting
        )
    }
}

@Composable
private fun Confirm(asked: MeetingsQuestion, state: MeetingsState, onIntent: (MeetingsIntent) -> Unit) {
    val (title, message) = when (asked) {
        is MeetingsQuestion.DeleteMeeting -> {
            stringResource(Res.string.meetings_delete_title) to stringResource(Res.string.meetings_delete_message)
        }

        MeetingsQuestion.DeleteModel -> {
            stringResource(Res.string.meetings_delete_model_title) to
                stringResource(Res.string.meetings_delete_model_message, formatBytes(state.model.downloadBytes))
        }
    }

    NotekeaConfirmDialog(
        title,
        message,
        stringResource(Res.string.meetings_delete),
        stringResource(Res.string.meetings_cancel),
        { onIntent(MeetingsIntent.OnDeleteConfirm) },
        { onIntent(MeetingsIntent.OnDeleteDismiss) },
        isDestructive = true
    )
}

@Preview
@Composable
private fun MeetingsContentPreview() {
    NotekeaPreviewThemes {
        Column { MeetingsContent(MeetingsPreviewData.recording, {}) }
    }
}
