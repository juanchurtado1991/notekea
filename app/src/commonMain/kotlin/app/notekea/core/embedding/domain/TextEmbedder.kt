package app.notekea.core.embedding.domain

import app.notekea.core.domain.Outcome

/**
 * Turns texts into vectors whose closeness is closeness in meaning. Runs off the UI thread; a cancelled call stops
 * between texts.
 */
interface TextEmbedder {
    /** Vectors of different models are not comparable, so a new id makes the index start over. */
    val modelId: String

    val dimensions: Int

    /** As the model counts them: a longer text is refused, never cut. */
    val maxTokens: Int

    /** One vector per text, in order, each of length 1, so their dot product is their cosine similarity. */
    suspend fun embed(texts: List<String>): Outcome<List<FloatArray>, EmbeddingError>
}
