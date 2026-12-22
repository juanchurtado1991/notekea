package app.notekea.editor.domain

import kotlinx.coroutines.flow.Flow

/**
 * Makes a video small enough for GitHub's file limit: H.264 at the best quality that fits, with FFmpeg downloaded the
 * first time and checked against its checksum. Collecting runs it; cancelling stops it.
 */
interface VideoCompressor {
    /** Whether the video at [source] is over [maxBytes], and so is compressed before it is attached. */
    suspend fun isOverLimit(source: String, maxBytes: Long): Boolean

    /** A copy of the video at [source] under [maxBytes], as an `.mp4` of the same name in a folder of its own. */
    fun compress(source: String, maxBytes: Long): Flow<CompressStep>

    /** Deletes a compressed copy once it is attached. */
    suspend fun discard(path: String)
}
