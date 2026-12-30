package app.notekea.feature.meetings.domain

/** A stretch of one track with speech, in frames of [SoundFrames]. */
data class SpeechTurn(val voice: MeetingVoice, val frames: IntRange) {
    val length: Int get() = frames.last - frames.first + 1
}
