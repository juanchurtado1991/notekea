package app.notekea.ai.domain

/** [videoMemoryGb] is the dedicated GPU's, null when none or unreadable; Apple silicon's GPU shares the RAM. */
data class Hardware(
    val memoryGb: Int,
    val videoMemoryGb: Int?,
    val sharesMemoryWithGpu: Boolean = false
)
