package app.notekea.feature.meetings.domain

import app.notekea.core.common.Outcome

/**
 * Finds what the model makes up where there is only noise. Given the same sound a little later, it writes again what
 * somebody said, and something else where nobody spoke.
 */
class HearAgainUseCase(private val store: MeetingStore, private val speechReader: SpeechReader) {
    /**
     * [read] of one voice, whose frames have the energies of [track]. What is not heard again is left as doubtful.
     * [onStep] says whether the reading waits for the memory.
     */
    suspend operator fun invoke(
        id: String,
        track: FloatArray,
        read: List<TurnWords>,
        onStep: suspend (isPaused: Boolean) -> Unit
    ): Outcome<List<TurnWords>, MeetingError> {
        val kept = read.toMutableList()

        for ((before, after) in SHIFTS) {
            val doubtful = doubtfulIn(track, read).filter { kept[it].text.isNotEmpty() }
            if (doubtful.isEmpty()) break

            val again = speechReader.read(
                doubtful.size,
                { store.soundOf(id, read[doubtful[it]].turn, before, after) },
                { onStep(true) }
            ) { index, text ->
                val first = read[doubtful[index]]
                if (!SaidAgain.isSame(first.text, text)) kept[doubtful[index]] = TurnWords(first.turn, "", true)
                onStep(false)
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

    private companion object {
        private const val SHIFT = SoundFrames.FRAMES_PER_SECOND / 2

        // Frames of silence put before the sound and after it.
        val SHIFTS = listOf(SHIFT to 0, 0 to SHIFT)
    }
}
