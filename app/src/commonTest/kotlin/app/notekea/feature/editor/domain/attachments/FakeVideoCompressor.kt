package app.notekea.feature.editor.domain.attachments

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FakeVideoCompressor(
    val sizes: MutableMap<String, Long> = mutableMapOf(),
    var steps: List<CompressStep> = emptyList(),
    var isStuck: Boolean = false,
    var failure: Throwable? = null
) : VideoCompressor {
    val discarded = mutableListOf<String>()
    val compressed = mutableListOf<String>()
    var toolBytes: Long? = null

    override suspend fun toolDownloadBytes(): Long? = toolBytes

    override suspend fun isOverLimit(source: String, maxBytes: Long): Boolean = (sizes[source] ?: 0L) > maxBytes

    override fun compress(source: String, maxBytes: Long): Flow<CompressStep> = flow {
        compressed += source
        steps.forEach { emit(it) }
        failure?.let { throw it }
        if (isStuck) awaitCancellation()
    }

    override suspend fun discard(path: String) {
        discarded += path
    }
}
