package app.notekea.feature.ai.data

import com.ghost.serialization.annotations.GhostSerialization

@GhostSerialization
data class ChatModelJson(
    val size: String,
    val name: String,
    val file: ModelFileJson,
    val minimumMemoryGb: Int,
    val minimumMemoryWithGpuGb: Int,
    val minimumVideoMemoryGb: Int,
    val isTested: Boolean = true
)
