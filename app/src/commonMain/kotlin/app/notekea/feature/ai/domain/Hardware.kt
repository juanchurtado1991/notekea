package app.notekea.feature.ai.domain

data class Hardware(
    val memoryGb: Int,
    val videoMemoryGb: Int?,
    val sharesMemoryWithGpu: Boolean = false
)
