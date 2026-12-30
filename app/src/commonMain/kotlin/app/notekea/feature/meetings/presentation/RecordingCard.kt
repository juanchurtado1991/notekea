package app.notekea.feature.meetings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.NotekeaCard
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.fields.NotekeaSwitch
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.feature.meetings.domain.MeetingText
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.RecordingSession
import app.notekea.resources.Res
import app.notekea.resources.meetings_consent
import app.notekea.resources.meetings_not_recorded
import app.notekea.resources.meetings_nothing_heard
import app.notekea.resources.meetings_others
import app.notekea.resources.meetings_others_detail
import app.notekea.resources.meetings_promise
import app.notekea.resources.meetings_promise_detail
import app.notekea.resources.meetings_record
import app.notekea.resources.meetings_stop
import app.notekea.resources.meetings_you
import app.notekea.resources.meetings_you_detail
import org.jetbrains.compose.resources.stringResource

private const val DOT_DP = 9

@Composable
internal fun RecordingCard(state: MeetingsState, onIntent: (MeetingsIntent) -> Unit, modifier: Modifier = Modifier) {
    NotekeaCard(modifier) {
        Column(
            Modifier.fillMaxWidth().padding(NotekeaDimensions.SpacingM),
            Arrangement.spacedBy(NotekeaDimensions.SpacingL)
        ) {
            if (state.session == null) Start(onIntent) else Recording(state.session, onIntent)
            MeetingVoice.entries.forEach { VoiceRow(it, state, onIntent) }
            NotekeaMutedText(stringResource(Res.string.meetings_consent))
            if (state.model.isInstalled == false) SpeechModelDownload(state.model, onIntent)
        }
    }
}

@Composable
private fun Start(onIntent: (MeetingsIntent) -> Unit) = ActionLine(
    { NotekeaButton(stringResource(Res.string.meetings_record), { onIntent(MeetingsIntent.OnRecord) }) }
) { modifier ->
    Column(modifier) {
        Text(stringResource(Res.string.meetings_promise), style = MaterialTheme.typography.titleMedium)
        NotekeaMutedText(stringResource(Res.string.meetings_promise_detail))
    }
}

@Composable
private fun Recording(session: RecordingSession, onIntent: (MeetingsIntent) -> Unit) = ActionLine(
    {
        NotekeaButton(
            stringResource(Res.string.meetings_stop),
            { onIntent(MeetingsIntent.OnStop) },
            style = NotekeaButtonStyle.DESTRUCTIVE
        )
    }
) { modifier ->
    Row(modifier, Arrangement.spacedBy(NotekeaDimensions.SpacingM), Alignment.CenterVertically) {
        Box(Modifier.size(DOT_DP.dp).background(MaterialTheme.colorScheme.error, CircleShape))

        Text(
            MeetingText.timeOf(session.elapsed.inWholeSeconds.toInt()),
            style = MaterialTheme.typography.headlineMedium
        )
    }
}

@Composable
private fun ActionLine(action: @Composable () -> Unit, content: @Composable (Modifier) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        Arrangement.spacedBy(NotekeaDimensions.SpacingL),
        Alignment.CenterVertically
    ) {
        content(Modifier.weight(1f))
        action()
    }
}

@Composable
private fun VoiceRow(voice: MeetingVoice, state: MeetingsState, onIntent: (MeetingsIntent) -> Unit) {
    val name = stringResource(if (voice == MeetingVoice.OTHERS) Res.string.meetings_others else Res.string.meetings_you)
    val session = state.session
    val problem = session?.problems?.get(voice)

    ActionLine(
        {
            when {
                session == null -> {
                    NotekeaSwitch(voice in state.voices, { onIntent(MeetingsIntent.OnVoiceToggle(voice)) }, name)
                }

                voice in state.voices && problem == null -> {
                    SoundMeter(session.levels[voice] ?: 0f)
                }
            }
        }
    ) { modifier ->
        Row(modifier, Arrangement.spacedBy(NotekeaDimensions.SpacingM), Alignment.CenterVertically) {
            Icon(
                if (voice == MeetingVoice.OTHERS) NotekeaIcons.Speakers else NotekeaIcons.Microphone,
                null,
                Modifier.size(NotekeaDimensions.IconSize),
                MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column {
                Text(name, style = MaterialTheme.typography.bodyMedium)

                if (problem == null) {
                    NotekeaMutedText(detailOf(voice, state))
                } else {
                    Text(
                        meetingErrorText(problem),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun detailOf(voice: MeetingVoice, state: MeetingsState): String = stringResource(
    when {
        state.session != null && voice !in state.voices -> Res.string.meetings_not_recorded
        state.session != null && voice !in state.session.heard -> Res.string.meetings_nothing_heard
        voice == MeetingVoice.OTHERS -> Res.string.meetings_others_detail
        else -> Res.string.meetings_you_detail
    }
)
