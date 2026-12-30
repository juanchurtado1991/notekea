package app.notekea.feature.meetings.domain

interface MeetingSound {
    /**
     * Gives the sound of [voice] as it comes, as [SoundFrames] says, until cancelled: it returns only when it cannot go
     * on. A device that is taken away is followed by the one the system uses next.
     */
    suspend fun listen(voice: MeetingVoice, onSamples: suspend (ByteArray) -> Unit): MeetingError
}
