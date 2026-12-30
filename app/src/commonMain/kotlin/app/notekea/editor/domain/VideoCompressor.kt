package app.notekea.editor.domain

import kotlinx.coroutines.flow.Flow

interface VideoCompressor {
    suspend fun isOverLimit(source: String, maxBytes: Long): Boolean

    fun compress(source: String, maxBytes: Long): Flow<CompressStep>

    suspend fun discard(path: String)
}
