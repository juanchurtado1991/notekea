package app.notekea.ai.domain

/**
 * How the model in use loads on this machine: its file at [modelPath] and the reranker's at [rerankerPath], with
 * [slots] replies side by side, [contextTokens] for each, and on the GPU when [onGpu], [gpuShare] of its layers.
 */
data class ModelSetup(
    val size: ModelSize,
    val modelPath: String,
    val rerankerPath: String,
    val slots: Int,
    val contextTokens: Int,
    val onGpu: Boolean,
    val gpuShare: Float = 1f
) {
    companion object {
        /** A slot's context: the pipeline uses about 2k tokens (docs/spikes/2026-11-07-llm-parallel.md). */
        const val CONTEXT_TOKENS = 4_096
        private const val GPU_SLOTS = 4
        private const val LARGE_MEMORY_GB = 16
        private const val LARGE_MEMORY_SLOTS = 2

        /** The least of a model's layers on the GPU worth it: below half, the CPU's layers set the pace. */
        const val LEAST_GPU_SHARE = 0.5f

        /**
         * The setup of [model] on [hardware]: on its GPU with 4 slots when the GPU holds half the model or more,
         * the rest of its layers on the CPU (Apple silicon's GPU shares the RAM, [sharesMemoryWithGpu]); on the CPU
         * otherwise, with 2 slots from 16 GB of RAM and 1 below.
         */
        fun of(
            model: ChatModel,
            hardware: Hardware,
            sharesMemoryWithGpu: Boolean,
            modelPath: String,
            rerankerPath: String
        ): ModelSetup {
            val isSharedGpu =
                sharesMemoryWithGpu && hardware.memoryGb >= model.minimumMemoryWithGpuGb

            // A GPU that holds part of the model takes that share of its layers, the rest on the CPU.
            val share = if (isSharedGpu) 1f else gpuShareOf(model = model, hardware = hardware)
            val onGpu = share > 0f

            val slots = when {
                onGpu -> GPU_SLOTS
                hardware.memoryGb >= LARGE_MEMORY_GB -> LARGE_MEMORY_SLOTS
                else -> 1
            }

            return ModelSetup(
                size = model.size,
                modelPath = modelPath,
                rerankerPath = rerankerPath,
                slots = slots,
                contextTokens = CONTEXT_TOKENS,
                onGpu = onGpu,
                gpuShare = share
            )
        }

        private fun gpuShareOf(model: ChatModel, hardware: Hardware): Float {
            val share = (hardware.videoMemoryGb ?: 0).toFloat() / model.minimumVideoMemoryGb
            return if (share < LEAST_GPU_SHARE) 0f else share.coerceAtMost(maximumValue = 1f)
        }
    }
}
