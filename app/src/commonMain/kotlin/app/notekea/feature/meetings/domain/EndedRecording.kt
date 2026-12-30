package app.notekea.feature.meetings.domain

/** [meeting] is null when nothing was recorded, and [error] when the person stopped it. */
data class EndedRecording(val meeting: Meeting?, val error: MeetingError? = null)
