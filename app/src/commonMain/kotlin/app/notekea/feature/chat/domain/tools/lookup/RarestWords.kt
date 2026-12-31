package app.notekea.feature.chat.domain.tools.lookup

internal object RarestWords {
    fun rankedOf(written: List<List<String>>): List<Int> = tiedOf(written).flatten()

    /** From the rarest words to the commonest, those that write as rare ones together, in their order. */
    fun tiedOf(written: List<List<String>>): List<List<Int>> {
        val writers = written
            .flatten()
            .groupingBy { it }
            .eachCount()

        return written
            .mapIndexed { index, words ->
                index to words.sumOf { 1.0 / writers.getValue(it) }
            }.filter { it.second > 0.0 }
            .groupBy({ it.second }, { it.first })
            .toList()
            .sortedByDescending { it.first }
            .map { it.second }
    }
}
