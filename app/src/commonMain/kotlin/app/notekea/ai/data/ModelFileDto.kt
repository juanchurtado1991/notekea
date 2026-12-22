package app.notekea.ai.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class ModelFileDto(
    val fileName: String,
    val url: String,
    val sizeBytes: Long,
    val sha256: String
)
