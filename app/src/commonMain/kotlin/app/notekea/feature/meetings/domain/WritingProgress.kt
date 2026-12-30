package app.notekea.feature.meetings.domain

/**
 * How much of a meeting is heard. Any turn may have to be heard [HEARINGS] times, so all of them are work left until it
 * is known that a turn needs no more: the work never grows, and it ends when there is nothing left to hear.
 */
class WritingProgress(
    private val energies: Map<MeetingVoice, FloatArray>,
    private val send: suspend (WritingStep) -> Unit
) {
    private val total = energies.values.sumOf { track -> track.count { it > 0 } } * HEARINGS
    private val hearings = mutableMapOf<SpeechTurn, Int>()
    private var done = 0

    suspend fun heard(turn: SpeechTurn) {
        count(turn, hearings.getOrElse(turn) { 0 } + 1)
        tell(false)
    }

    /** None of [turns] has to be heard any more. */
    suspend fun settled(turns: List<SpeechTurn>) {
        if (turns.isEmpty()) return
        turns.forEach { count(it, HEARINGS) }
        tell(false)
    }

    /** The chat has the memory now. */
    suspend fun waiting() = tell(true)

    /** Counts the frames with sound: they are the same ones wherever a track is cut. */
    private fun count(turn: SpeechTurn, times: Int) {
        val track = energies.getValue(turn.voice)
        done += (times - (hearings.put(turn, times) ?: 0)) * turn.frames.count { track[it] > 0 }
    }

    private suspend fun tell(isPaused: Boolean) = send(WritingStep.Writing(done, total, isPaused))

    private companion object {
        const val HEARINGS = 1 + HearAgainUseCase.TIMES
    }
}
