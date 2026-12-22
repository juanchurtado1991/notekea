package app.notekea.core.notes.domain.index

/**
 * Reciprocal rank fusion: an item scores 1 / ([CONSTANT] + rank) in each ranking, highest total first. Only ranks
 * count; ties keep first appearance order.
 */
object RankFusion {
    fun <K> merge(rankings: List<List<K>>): List<Pair<K, Float>> {
        val scores = LinkedHashMap<K, Float>()

        rankings.forEach { ranking ->
            ranking.forEachIndexed { rank, item ->
                scores[item] =
                    (scores[item] ?: 0f) + 1f / (CONSTANT + rank + 1)
            }
        }

        return scores
            .entries
            .sortedByDescending { it.value }
            .map {
                it.key to it.value
            }
    }

    // The usual constant of reciprocal rank fusion: it keeps the first few ranks from outweighing the rest.
    private const val CONSTANT = 60
}
