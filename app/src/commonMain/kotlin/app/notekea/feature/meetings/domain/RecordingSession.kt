package app.notekea.feature.meetings.domain

import kotlin.time.Duration

/**
 * The meeting being recorded. [levels] go from 0 to 1. [heard] are the voices with any sound so far: a Mac that did not
 * allow it gives only silence, and says nothing.
 */
data class RecordingSession(
    val meeting: Meeting,
    val elapsed: Duration = Duration.ZERO,
    val levels: Map<MeetingVoice, Float> = emptyMap(),
    val heard: Set<MeetingVoice> = emptySet(),
    val problems: Map<MeetingVoice, MeetingError> = emptyMap()
)
