package app.notekea.ai.domain

import app.notekea.core.download.domain.DownloadFile
import app.notekea.core.llm.domain.ModelSize

/**
 * A machine can chat with it with [minimumMemoryGb] of RAM, or [minimumMemoryWithGpuGb] with a GPU of
 * [minimumVideoMemoryGb] or one that holds half of it ([gpuShareOn]). Only an [isTested] model is recommended.
 */
data class ChatModel(
    val size: ModelSize,
    val name: String,
    val file: DownloadFile,
    val minimumMemoryGb: Int,
    val minimumMemoryWithGpuGb: Int,
    val minimumVideoMemoryGb: Int,
    val isTested: Boolean = true
) {
    /** Whether [hardware] runs this model on the CPU, or on a GPU that holds half of it or more or shares the RAM. */
    fun fits(hardware: Hardware): Boolean {
        // Review 2026-12-11: a Mac reports no video memory, so its shared GPU never counted and a 24 GB Mac was
        // told it lacked memory for a model ModelSetup runs on Metal from 16 GB.
        // A GPU that shares the RAM takes the model from it, beside the system: a 16 GB Mac gets the Compact model
        // (the developer's goal of 2026-12-10), a 24 GB one the Standard.
        val hasGpu = hardware.sharesMemoryWithGpu || gpuShareOn(hardware = hardware) > 0f
        val shared = if (hardware.sharesMemoryWithGpu) SHARED_SYSTEM_GB else 0
        val fitsGpu = hasGpu && hardware.memoryGb >= minimumMemoryWithGpuGb + shared
        return hardware.memoryGb >= minimumMemoryGb || fitsGpu
    }

    /** The share of layers [hardware]'s GPU holds after the reranker and fixed buffers: half or more, else none. */
    fun gpuShareOn(hardware: Hardware): Float {
        val free = (hardware.videoMemoryGb ?: 0) - FIXED_VIDEO_GB
        val share = free.toFloat() / (minimumVideoMemoryGb - FIXED_VIDEO_GB)
        return if (share < LEAST_GPU_SHARE) 0f else share.coerceAtMost(1f)
    }

    private companion object {
        const val LEAST_GPU_SHARE = 0.5f
        const val FIXED_VIDEO_GB = 1

        // What a Mac's system and apps keep of the RAM its GPU shares.
        const val SHARED_SYSTEM_GB = 8
    }
}
