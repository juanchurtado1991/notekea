package app.notekea.feature.meetings.domain

sealed interface MeetingError {
    /** The computer has nothing to listen to for [voice]: no speakers, or no microphone. */
    data class NoDevice(val voice: MeetingVoice) : MeetingError

    data class NotAllowed(val voice: MeetingVoice) : MeetingError

    /** This system cannot give the sound of [voice], as a macOS before 14.4. */
    data class NotSupported(val voice: MeetingVoice) : MeetingError

    /** The sound could not be written or read: a full disk, most often. */
    data object Storage : MeetingError

    data object NoModel : MeetingError

    data object ModelFailed : MeetingError

    data object NoSpeech : MeetingError

    data object NoteNotWritten : MeetingError
}
