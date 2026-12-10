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
    /** Whether [hardware] can chat with this model, on the CPU or on its GPU, the GPU holding half of it or more. */
    fun fits(hardware: Hardware): Boolean {
        val fitsGpu =
            gpuShareOn(hardware = hardware) > 0f && hardware.memoryGb >= minimumMemoryWithGpuGb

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
    }
}
