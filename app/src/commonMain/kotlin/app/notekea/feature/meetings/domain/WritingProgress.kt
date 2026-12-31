package app.notekea.feature.meetings.domain

/**
 * How much of a meeting is heard. Any turn may have to be heard [HEARINGS] times, so all of them are work left until it
 * is known that a turn needs no more: the work never grows, and it ends when there is nothing left to hear.
 */
data class WritingProgress(
    private val energies: Map<MeetingVoice, FloatArray>,
    private val hearings: Map<SpeechTurn, Int> = emptyMap(),
    private val isPaused: Boolean = false
) {
    // The frames with sound are the same ones wherever a track is cut.
    val step: WritingStep.Writing
        get() = WritingStep.Writing(
            hearings.entries.sumOf { (turn, times) -> times * soundIn(turn.voice, turn.frames) },
            energies.entries.sumOf { (voice, track) -> HEARINGS * soundIn(voice, track.indices) },
            isPaused
        )

    fun heard(turn: SpeechTurn): WritingProgress =
        copy(hearings = hearings + (turn to hearings.getOrElse(turn) { 0 } + 1), isPaused = false)

    /** None of [turns] has to be heard any more. */
    fun settled(turns: List<SpeechTurn>): WritingProgress =
        copy(hearings = hearings + turns.associateWith { HEARINGS }, isPaused = false)

    /** The chat has the memory now. */
    fun waiting(): WritingProgress = copy(isPaused = true)

    private fun soundIn(voice: MeetingVoice, frames: IntRange): Int {
        val track = energies.getValue(voice)
        return frames.count { track[it] > 0 }
    }

    private companion object {
        const val HEARINGS = 1 + HearAgainUseCase.TIMES
    }
}
