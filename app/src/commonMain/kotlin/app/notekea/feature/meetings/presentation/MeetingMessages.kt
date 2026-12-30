package app.notekea.feature.meetings.presentation

import androidx.compose.runtime.Composable
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.resources.Res
import app.notekea.resources.meetings_error_model
import app.notekea.resources.meetings_error_no_device
import app.notekea.resources.meetings_error_no_microphone
import app.notekea.resources.meetings_error_no_model
import app.notekea.resources.meetings_error_no_speech
import app.notekea.resources.meetings_error_not_allowed
import app.notekea.resources.meetings_error_not_open
import app.notekea.resources.meetings_error_not_supported
import app.notekea.resources.meetings_error_note
import app.notekea.resources.meetings_error_storage
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun meetingErrorText(error: MeetingError): String = stringResource(
    when (error) {
        is MeetingError.NoDevice -> when (error.voice) {
            MeetingVoice.OTHERS -> Res.string.meetings_error_no_device
            MeetingVoice.YOU -> Res.string.meetings_error_no_microphone
        }

        is MeetingError.NotOpen -> Res.string.meetings_error_not_open

        is MeetingError.NotAllowed -> Res.string.meetings_error_not_allowed

        is MeetingError.NotSupported -> Res.string.meetings_error_not_supported

        MeetingError.Storage -> Res.string.meetings_error_storage

        MeetingError.NoModel -> Res.string.meetings_error_no_model

        MeetingError.ModelFailed -> Res.string.meetings_error_model

        MeetingError.NoSpeech -> Res.string.meetings_error_no_speech

        MeetingError.NoteNotWritten -> Res.string.meetings_error_note
    }
)
