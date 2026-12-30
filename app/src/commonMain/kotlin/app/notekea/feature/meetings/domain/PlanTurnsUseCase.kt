package app.notekea.feature.meetings.domain

/**
 * Splits the track of a voice where the other one starts to speak, in parts short enough for the speech model. Loudness
 * only says where to cut: what is left out has no sound at all, as a low voice can be quieter than the noise of
 * another.
 */
class PlanTurnsUseCase {
    /**
     * [wordless] are the turns already read in which nobody was understood: what sounds in them is noise and cuts
     * nobody.
     */
    operator fun invoke(
        energies: Map<MeetingVoice, FloatArray>,
        voice: MeetingVoice,
        wordless: List<SpeechTurn> = emptyList()
    ): List<SpeechTurn> {
        val track = energies.getValue(voice)
        val cuts = listOf(0) + startsOf(energies, voice, wordless) + track.size

        return cuts
            .distinct()
            .zipWithNext { start, next -> partsOf(track, start until next) }
            .flatten()
            .map { SpeechTurn(voice, it) }
    }

    /** Where [voice] speaks again after the other one. A pause alone does not end a turn. */
    private fun startsOf(
        energies: Map<MeetingVoice, FloatArray>,
        voice: MeetingVoice,
        wordless: List<SpeechTurn>
    ): List<Int> {
        val runs = energies
            .flatMap { (speaker, track) -> SpeechFinder.runsIn(track).map { SpeechTurn(speaker, it) } }
            .filterNot { run -> wordless.any { it.voice == run.voice && run.frames.first in it.frames } }
            .sortedBy { it.frames.first }

        // A frame before: a word often starts quieter than the frame that shows it.
        return runs
            .zipWithNext()
            .filter { (before, run) -> run.voice == voice && before.voice != voice }
            .map { (_, run) -> (run.frames.first - 1).coerceAtLeast(0) }
    }

    /** Cut where it is quietest in the second half of what fits, so that no word is split. */
    private fun partsOf(track: FloatArray, frames: IntRange): List<IntRange> {
        val parts = mutableListOf<IntRange>()
        var rest = withSound(track, frames)

        while (rest.last - rest.first >= MAX_FRAMES) {
            val cut = (rest.first + MAX_FRAMES / 2 until rest.first + MAX_FRAMES).minBy { track[it] }
            parts += withSound(track, rest.first..cut)
            rest = withSound(track, cut + 1..rest.last)
        }

        return if (rest.isEmpty()) parts else parts + listOf(rest)
    }

    /** [frames] without the ones with no sound at its ends. */
    private fun withSound(track: FloatArray, frames: IntRange): IntRange {
        val first = frames.firstOrNull { track[it] > 0 } ?: return IntRange.EMPTY
        return first..frames.last { track[it] > 0 }
    }

    companion object {
        const val MAX_SECONDS = 30
        private const val MAX_FRAMES = MAX_SECONDS * SoundFrames.FRAMES_PER_SECOND
    }
}
