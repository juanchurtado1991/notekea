package app.notekea.core.embedding.domain

import app.notekea.core.domain.Outcome

interface TextEmbedder {
    /** Vectors of different models are not comparable, so a new id rebuilds the index. */
    val modelId: String

    val dimensions: Int

    /** A longer text is refused, never cut. */
    val maxTokens: Int

    suspend fun embed(texts: List<String>): Outcome<List<FloatArray>, EmbeddingError>
}
