package app.notekea.feature.meetings.data

import app.notekea.feature.meetings.domain.MeetingVoice

/** The sound of an operating system. A conversation with it stays on one meeting's voice, and is closed with it. */
internal interface SoundSystem : AutoCloseable {
    /** The device [voice] is heard from now, or null when there is none. */
    fun deviceOf(voice: MeetingVoice): String?

    fun open(voice: MeetingVoice, device: String): SoundTrack
}
