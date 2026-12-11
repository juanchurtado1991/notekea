package app.notekea.ai.domain

/**
 * A chat model of the catalog: its [size], the [name] shown and its [file]. A machine can chat with it when it has
 * [minimumMemoryGb] of RAM, or [minimumMemoryWithGpuGb] with a GPU of [minimumVideoMemoryGb] or one that holds half of
 * it ([gpuShareOn]). Only a model Notekea measured ([isTested]) is recommended.
 */
data class ChatModel(
    val size: ModelSize,
    val name: String,
    val file: ModelFile,
    val minimumMemoryGb: Int,
    val minimumMemoryWithGpuGb: Int,
    val minimumVideoMemoryGb: Int,
    val isTested: Boolean = true
) {
    /**
     * Whether [hardware] can chat with this model, on the CPU or on its GPU: one holding half of it or more, or one
     * that shares the RAM (Apple silicon), as [ModelSetup.of] runs it.
     */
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

    /**
     * The share of this model's layers [hardware]'s GPU holds once the reranker and the buffers no share makes smaller
     * are on it: half of them or more, else none. Half on the GPU was 1.6 times slower than all (the 12B, 2026-12-10).
     */
    fun gpuShareOn(hardware: Hardware): Float {
        val free = (hardware.videoMemoryGb ?: 0) - FIXED_VIDEO_GB
        val share = free.toFloat() / (minimumVideoMemoryGb - FIXED_VIDEO_GB)
        return if (share < LEAST_GPU_SHARE) 0f else share.coerceAtMost(maximumValue = 1f)
    }

    private companion object {
        const val LEAST_GPU_SHARE = 0.5f
        const val FIXED_VIDEO_GB = 1

        // What a Mac's system and apps keep of the RAM its GPU shares.
        const val SHARED_SYSTEM_GB = 8
    }
}
