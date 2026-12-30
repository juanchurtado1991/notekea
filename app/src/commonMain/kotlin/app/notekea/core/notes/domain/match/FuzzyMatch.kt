package app.notekea.core.notes.domain.match

data class FuzzyMatch(val score: Int, val ranges: List<IntRange>) {
    companion object {
        val EVERYTHING = FuzzyMatch(0, emptyList())
    }
}
