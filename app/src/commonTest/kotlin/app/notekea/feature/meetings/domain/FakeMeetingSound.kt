package app.notekea.feature.meetings.domain

import kotlin.time.Duration
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

/**
 * Is not there the times [absences] says, and then does not open the times [refusals] says. Then gives each voice's pieces, each after its wait as a device does, and
 * then its problem or nothing more.
 */
class FakeMeetingSound : MeetingSound {
    val pieces = mutableMapOf<MeetingVoice, List<Pair<Duration, ByteArray>>>()
    val absences = mutableMapOf<MeetingVoice, Int>()
    val refusals = mutableMapOf<MeetingVoice, Int>()
    val problems = mutableMapOf<MeetingVoice, MeetingError>()

    override suspend fun listen(voice: MeetingVoice, onSamples: suspend (ByteArray) -> Unit): MeetingError {
        val absence = absences[voice] ?: 0

        if (absence > 0) {
            absences[voice] = absence - 1
            return MeetingError.NoDevice(voice)
        }

        val refusal = refusals[voice] ?: 0

        if (refusal > 0) {
            refusals[voice] = refusal - 1
            return MeetingError.NotOpen(voice)
        }

        pieces[voice].orEmpty().forEach { (wait, samples) ->
            delay(wait)
            onSamples(samples)
        }

        return problems[voice] ?: awaitCancellation()
    }
}
