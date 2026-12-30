package app.notekea.autotest

import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingSound
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.SoundFrames
import kotlinx.coroutines.delay

/** Never the sound of the computer that runs the cases: the others say something each second, and you say nothing. */
class StandInMeetingSound : MeetingSound {
    override suspend fun listen(voice: MeetingVoice, onSamples: suspend (ByteArray) -> Unit): MeetingError {
        while (true) {
            repeat(PARTS_PER_SECOND) { part ->
                delay(MILLIS_PER_PART)
                val isSpeech = voice == MeetingVoice.OTHERS && part >= PARTS_PER_SECOND / 2
                onSamples(ByteArray(SoundFrames.BYTES_PER_SECOND / PARTS_PER_SECOND) { if (isSpeech) LOUD else 0 })
            }
        }
    }

    private companion object {
        const val PARTS_PER_SECOND = 10
        const val MILLIS_PER_PART = 100L
        const val LOUD: Byte = 20
    }
}
