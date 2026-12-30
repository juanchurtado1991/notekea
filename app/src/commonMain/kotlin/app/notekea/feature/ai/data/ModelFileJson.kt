package app.notekea.feature.ai.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class ModelFileJson(
    val fileName: String,
    val url: String,
    val sizeBytes: Long,
    val sha256: String
)
