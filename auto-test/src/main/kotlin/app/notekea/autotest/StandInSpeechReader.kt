package app.notekea.autotest

import app.notekea.core.common.Outcome
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.SpeechReader

/** Hears [SAID] in every sound, with no model. */
class StandInSpeechReader : SpeechReader {
    @Volatile
    private var isBroken = false

    fun breakOnce() {
        isBroken = true
    }

    override suspend fun read(
        count: Int,
        soundAt: suspend (Int) -> Outcome<ByteArray, MeetingError>,
        onWait: suspend () -> Unit,
        onText: suspend (Int, String) -> Unit
    ): Outcome<Unit, MeetingError> {
        if (isBroken) {
            isBroken = false
            return Outcome.Failure(MeetingError.ModelFailed)
        }

        repeat(count) { onText(it, SAID) }
        return Outcome.Success(Unit)
    }

    companion object {
        const val SAID = "The pelican budget is approved."
    }
}
