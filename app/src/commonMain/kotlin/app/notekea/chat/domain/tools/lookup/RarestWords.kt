package app.notekea.chat.domain.tools.lookup

/**
 * Which texts write the rarest of a task's words: a word every text writes ("agreement" in a contract) tells none
 * apart, so each counts for less the more texts write it.
 */
internal object RarestWords {
    /** The places of the texts that write any, the best first; [written] holds the task's words each one writes. */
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
