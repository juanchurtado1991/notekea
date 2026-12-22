package app.notekea.clips.domain

import app.notekea.core.embedding.domain.TextEmbedder

/** How close in meaning each of [texts] is to [query], in their order; null when the model cannot say. */
internal suspend fun scoresOf(textEmbedder: TextEmbedder, query: String, texts: List<String>): List<Double>? {
    val vectors = textEmbedder.embed(listOf(query) + texts).valueOrNull() ?: return null
    val asked = vectors.first()

    return vectors.drop(n = 1).map { vector ->
        asked.indices.sumOf { (asked[it] * vector[it]).toDouble() }
    }
}
