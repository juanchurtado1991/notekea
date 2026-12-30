package app.notekea.feature.meetings.domain

import app.notekea.core.common.Outcome
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * Says [texts] in order, going on where it was when it is asked again, taking its time as a model does, and fails after
 * them with [failure] when there is one.
 */
class FakeSpeechReader(
    private val texts: List<String>,
    private val failure: MeetingError? = null,
    private val waitsAt: Int? = null
) : SpeechReader {
    val sounds = mutableListOf<ByteArray>()
    private var said = 0

    override suspend fun read(
        count: Int,
        soundAt: suspend (Int) -> Outcome<ByteArray, MeetingError>,
        onWait: suspend () -> Unit,
        onText: suspend (Int, String) -> Unit
    ): Outcome<Unit, MeetingError> {
        for (index in 0 until count) {
            when (val sound = soundAt(index)) {
                is Outcome.Failure -> return sound
                is Outcome.Success -> sounds += sound.value
            }

            if (said == waitsAt) onWait()
            delay(1.seconds)
            onText(index, texts.getOrNull(said++) ?: return Outcome.Failure(failure ?: MeetingError.ModelFailed))
        }

        return Outcome.Success(Unit)
    }
}
