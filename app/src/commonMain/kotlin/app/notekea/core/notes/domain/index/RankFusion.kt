package app.notekea.core.notes.domain.index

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

    private const val CONSTANT = 60
}
