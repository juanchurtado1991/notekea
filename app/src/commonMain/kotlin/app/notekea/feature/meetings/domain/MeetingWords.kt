package app.notekea.feature.meetings.domain

/** The words the app puts in a meeting's note, in the person's language. */
data class MeetingWords(
    val folder: String,
    val title: String,
    val voices: Map<MeetingVoice, String>,
    val notUnderstood: String
)
