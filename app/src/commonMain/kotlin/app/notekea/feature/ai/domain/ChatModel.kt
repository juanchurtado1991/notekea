package app.notekea.feature.ai.domain

import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.llm.domain.ModelSize

data class ChatModel(
    val size: ModelSize,
    val name: String,
    val file: DownloadFile,
    val minimumMemoryGb: Int,
    val minimumMemoryWithGpuGb: Int,
    val minimumVideoMemoryGb: Int,
    val isTested: Boolean = true
) {
    /** A Mac reports no video memory; its GPU shares the RAM. */
    fun fits(hardware: Hardware): Boolean {
        val shared = if (hardware.sharesMemoryWithGpu) SHARED_SYSTEM_GB else 0
        val fitsGpu = runsOnGpu(hardware) && hardware.memoryGb >= minimumMemoryWithGpuGb + shared
        return hardware.memoryGb >= minimumMemoryGb || fitsGpu
    }

    fun runsOnGpu(hardware: Hardware): Boolean = gpuShareOn(hardware) > 0f

    fun gpuShareOn(hardware: Hardware): Float {
        if (hardware.sharesMemoryWithGpu) return if (hardware.memoryGb >= minimumMemoryWithGpuGb) 1f else 0f

        val free = (hardware.videoMemoryGb ?: 0) - FIXED_VIDEO_GB
        val share = free.toFloat() / (minimumVideoMemoryGb - FIXED_VIDEO_GB)
        return if (share < LEAST_GPU_SHARE) 0f else share.coerceAtMost(1f)
    }

    private companion object {
        const val LEAST_GPU_SHARE = 0.5f
        const val FIXED_VIDEO_GB = 1

        const val SHARED_SYSTEM_GB = 8
    }
}
