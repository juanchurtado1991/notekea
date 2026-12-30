package app.notekea.feature.ai.domain

import app.notekea.core.llm.domain.ModelSize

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
        const val CONTEXT_TOKENS = 4_096
        private const val GPU_SLOTS = 4
        private const val LARGE_MEMORY_GB = 16
        private const val LARGE_MEMORY_SLOTS = 2

        fun of(
            model: ChatModel,
            hardware: Hardware,
            modelPath: String,
            rerankerPath: String
        ): ModelSetup {
            val isSharedGpu = hardware.sharesMemoryWithGpu && hardware.memoryGb >= model.minimumMemoryWithGpuGb

            val share = if (isSharedGpu) 1f else model.gpuShareOn(hardware)
            val onGpu = share > 0f

            val slots = when {
                onGpu -> GPU_SLOTS
                hardware.memoryGb >= LARGE_MEMORY_GB -> LARGE_MEMORY_SLOTS
                else -> 1
            }

            return ModelSetup(
                model.size,
                modelPath,
                rerankerPath,
                slots,
                CONTEXT_TOKENS,
                onGpu,
                share
            )
        }
    }
}
