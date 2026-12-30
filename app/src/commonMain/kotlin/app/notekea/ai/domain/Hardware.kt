package app.notekea.ai.domain

data class Hardware(
    val memoryGb: Int,
    val videoMemoryGb: Int?,
    val sharesMemoryWithGpu: Boolean = false
)
