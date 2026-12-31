package app.notekea.feature.chat.domain.tools.lookup

internal object RarestWords {
    fun rankedOf(written: List<List<String>>): List<Int> {
        val writers = written
            .flatten()
            .groupingBy { it }
            .eachCount()

        return written
            .mapIndexed { index, words ->
                index to words.sumOf { 1.0 / writers.getValue(it) }
            }.filter { it.second > 0.0 }
            .sortedByDescending { it.second }
            .map { it.first }
    }
}
