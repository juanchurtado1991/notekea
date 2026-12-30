package app.notekea.core.embedding.domain

sealed interface EmbeddingError {
    data class ModelMissing(val path: String) : EmbeddingError

    data class TextTooLong(val tokens: Int) : EmbeddingError

    data object EngineFailed : EmbeddingError
}
