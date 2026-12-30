package app.notekea.feature.meetings.domain

/** Splits the tracks into who speaks when, in the order they began, each short enough for the speech model. */
class PlanTurnsUseCase {
    operator fun invoke(energies: Map<MeetingVoice, FloatArray>): List<SpeechTurn> {
        val runs = energies
            .flatMap { (voice, track) -> SpeechFinder.runsIn(track).map { SpeechTurn(voice, it) } }
            .sortedBy { it.frames.first }

        val turns = mutableListOf<SpeechTurn>()

        // A pause does not end a turn: the other one speaking does, or no more fitting in it.
        runs.forEach { run ->
            val last = turns.lastOrNull()?.takeIf { it.voice == run.voice }

            if (last != null && run.frames.last - last.frames.first < MAX_FRAMES) {
                turns[turns.lastIndex] = last.copy(frames = last.frames.first..run.frames.last)
            } else {
                turns += run
            }
        }

        return turns.flatMap { piecesOf(withEdges(it, energies.getValue(it.voice).size), energies.getValue(it.voice)) }
    }

    /** A frame more at each side: a word often starts and ends quieter than the frame that shows it. */
    private fun withEdges(turn: SpeechTurn, frames: Int): SpeechTurn =
        turn.copy(frames = (turn.frames.first - 1).coerceAtLeast(0)..(turn.frames.last + 1).coerceAtMost(frames - 1))

    /** Cut where it is quietest in the second half of what fits, so that no word is split. */
    private fun piecesOf(turn: SpeechTurn, energies: FloatArray): List<SpeechTurn> {
        val pieces = mutableListOf<SpeechTurn>()
        var start = turn.frames.first

        while (turn.frames.last - start >= MAX_FRAMES) {
            val cut = (start + MAX_FRAMES / 2 until start + MAX_FRAMES).minBy { energies[it] }
            pieces += turn.copy(frames = start..cut)
            start = cut + 1
        }

        return pieces + turn.copy(frames = start..turn.frames.last)
    }

    companion object {
        const val MAX_SECONDS = 30
        private const val MAX_FRAMES = MAX_SECONDS * SoundFrames.FRAMES_PER_SECOND
    }
}
