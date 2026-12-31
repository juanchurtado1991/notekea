package app.notekea.feature.meetings.domain

import app.notekea.core.common.Outcome

/**
 * Finds what the model makes up where there is only noise. Given the same sound a little later, it writes again what
 * somebody said, and something else where nobody spoke.
 */
class HearAgainUseCase(private val store: MeetingStore, private val speechReader: SpeechReader) {
    /** [read] of one voice, whose frames have the energies of [track]. What is not heard again is left as doubtful. */
    suspend operator fun invoke(
        id: String,
        track: FloatArray,
        read: List<TurnWords>,
        onStep: suspend ((WritingProgress) -> WritingProgress) -> Unit
    ): Outcome<List<TurnWords>, MeetingError> {
        val kept = read.toMutableList()
        val doubtful = doubtfulIn(track, read).filter { read[it].text.isNotEmpty() }
        onStep { progress -> progress.settled((read.indices - doubtful.toSet()).map { read[it].turn }) }

        for ((before, after) in SHIFTS) {
            val left = doubtful.filterNot { kept[it].isDoubtful }
            if (left.isEmpty()) break

            val again = speechReader.read(
                left.size,
                { store.soundOf(id, read[left[it]].turn, before, after) },
                { onStep(WritingProgress::waiting) }
            ) { index, text ->
                val (turn, first) = read[left[index]]

                if (SaidAgain.isSame(first, text)) {
                    onStep { it.heard(turn) }
                } else {
                    kept[left[index]] = TurnWords(turn, "", true)
                    onStep { it.settled(listOf(turn)) }
                }
            }

            if (again is Outcome.Failure) return again
        }

        return Outcome.Success(kept)
    }

    /** The turns that are mostly quiet, and any whose others mostly have no words: there, even the loud is noise. */
    private fun doubtfulIn(track: FloatArray, read: List<TurnWords>): List<Int> {
        val others = read.size - 1
        val othersWithWords = read.count { it.text.isNotEmpty() } - 1
        if (othersWithWords * 2 <= others) return read.indices.toList()

        val loud = SpeechFinder.runsIn(track).flatten().toSet()
        return read.indices.filter { index -> read[index].turn.let { it.frames.count(loud::contains) * 2 < it.length } }
    }

    companion object {
        /** The most a turn is heard again. */
        const val TIMES = 2

        private const val SHIFT = SoundFrames.FRAMES_PER_SECOND / 2

        // Frames of silence put before the sound and after it.
        private val SHIFTS = listOf(SHIFT to 0, 0 to SHIFT)
    }
}
