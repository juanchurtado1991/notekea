package app.notekea.core.notes.domain

/**
 * A higher [score] is better; [ranges] are the matched characters, merged into runs. An empty search matches all with
 * score zero and no ranges.
 */
data class FuzzyMatch(
    val score: Int,
    val ranges: List<IntRange>
) {
    companion object {
        val EVERYTHING = FuzzyMatch(0, emptyList())
    }
}
