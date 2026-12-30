package app.notekea.feature.ai.data

/** llama.cpp's rerank reply may list documents in another order; quotes inside a document are escaped. */
object RerankScores {
    private val INDEX = Regex("""(?<!\\)"index"\s*:\s*(\d+)""")
    private val SCORE = Regex("""(?<!\\)"score"\s*:\s*(-?[0-9.]+(?:[eE][-+]?\d+)?)""")

    fun parse(json: String, count: Int): List<Float> {
        val scores = FloatArray(count) { Float.NEGATIVE_INFINITY }
        val indexes = INDEX.findAll(input = json).map { it.groupValues[1].toInt() }
        val values = SCORE.findAll(input = json).map { it.groupValues[1].toFloat() }

        indexes.zip(other = values).forEach { (index, score) ->
            if (index in 0 until count) scores[index] = score
        }

        return scores.toList()
    }
}
