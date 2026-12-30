package app.notekea.feature.editor.domain.attachments

import kotlinx.coroutines.flow.Flow

interface VideoCompressor {
    suspend fun isOverLimit(source: String, maxBytes: Long): Boolean

    /** The size of the tool to download before the first video, or null when there is nothing to download. */
    suspend fun toolDownloadBytes(): Long?

    fun compress(source: String, maxBytes: Long): Flow<CompressStep>

    suspend fun discard(path: String)
}
