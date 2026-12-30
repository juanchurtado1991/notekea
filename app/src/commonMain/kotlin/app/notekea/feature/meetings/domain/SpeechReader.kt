package app.notekea.feature.meetings.domain

import app.notekea.core.common.Outcome

/** The speech model. */
interface SpeechReader {
    /**
     * The words of each of [sounds] (WAV files), one at a time: the model is loaded for them and freed at the end.
     * [onWait] tells that the chat has the memory now, and that the reading goes on after it.
     */
    suspend fun read(
        count: Int,
        soundAt: suspend (Int) -> Outcome<ByteArray, MeetingError>,
        onWait: suspend () -> Unit,
        onText: suspend (Int, String) -> Unit
    ): Outcome<Unit, MeetingError>
}
