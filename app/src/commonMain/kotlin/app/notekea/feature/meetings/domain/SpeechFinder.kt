package app.notekea.feature.meetings.domain

import kotlin.math.log10
import kotlin.math.roundToInt

/**
 * Tells the loud from the quiet of each recording by its own levels (Otsu's method): microphones and rooms differ too
 * much for one level to serve them all. It is a guess, good to know where to cut: a low voice can be in the quiet.
 */
object SpeechFinder {
    /** The runs of frames louder than the quiet, from the mean energy of each frame. */
    fun runsIn(energies: FloatArray): List<IntRange> {
        val levels = energies.map(::levelOf)
        val quiet = quietLevelOf(levels.filter { it > 0 }) ?: return emptyList()
        val runs = mutableListOf<IntRange>()

        levels.forEachIndexed { frame, level ->
            if (level <= quiet) return@forEachIndexed
            val last = runs.lastOrNull()
            if (last?.last == frame - 1) runs[runs.lastIndex] = last.first..frame else runs += frame..frame
        }

        return runs
    }

    /** In decibels over the smallest sound 16 bits can hold; 0 for no sound at all. */
    private fun levelOf(energy: Float): Int =
        if (energy <= 0f) 0 else (DECIBELS * log10(energy)).roundToInt().coerceIn(1, MAX_LEVEL)

    private fun quietLevelOf(levels: List<Int>): Int? {
        if (levels.isEmpty()) return null
        val counts = IntArray(MAX_LEVEL + 1)
        levels.forEach { counts[it]++ }

        val total = levels.sumOf { it.toDouble() }
        var below = 0
        var sumBelow = 0.0
        var best = 0.0
        var quiet = 0

        for (level in counts.indices) {
            below += counts[level]
            sumBelow += level.toDouble() * counts[level]
            val above = levels.size - below
            if (below == 0 || above == 0) continue

            val apart = sumBelow / below - (total - sumBelow) / above
            val between = below.toDouble() * above * apart * apart

            if (between > best) {
                best = between
                quiet = level
            }
        }

        return quiet
    }

    private const val DECIBELS = 10
    private const val MAX_LEVEL = 91
}
