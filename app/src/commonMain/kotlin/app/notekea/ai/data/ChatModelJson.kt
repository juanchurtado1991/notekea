package app.notekea.ai.data

import com.ghost.serialization.annotations.GhostSerialization

/** A chat model of `files/model-catalog.json`; [size] is a `ModelSize` id. */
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
