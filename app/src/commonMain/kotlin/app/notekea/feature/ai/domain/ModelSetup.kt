package app.notekea.feature.ai.domain

import app.notekea.core.llm.domain.ModelSize

data class ModelSetup(
    val size: ModelSize,
    val modelPath: String,
    val rerankerPath: String,
    val slots: Int,
    val contextTokens: Int,
    val onGpu: Boolean,
    val gpuShare: Float = 1f,
    val leavesRoomForSpeech: Boolean = false
) {
    companion object {
        const val CONTEXT_TOKENS = 4_096

        // The model that writes the meetings takes 1.6 GB while it reads.
        private const val SPEECH_MEMORY_GB = 2
        private const val GPU_SLOTS = 4
        private const val LARGE_MEMORY_GB = 16
        private const val LARGE_MEMORY_SLOTS = 2

        fun of(
            model: ChatModel,
            hardware: Hardware,
            modelPath: String,
            rerankerPath: String
        ): ModelSetup {
            val onGpu = model.runsOnGpu(hardware)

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
                model.gpuShareOn(hardware),
                model.fits(hardware.copy(memoryGb = hardware.memoryGb - SPEECH_MEMORY_GB))
            )
        }
    }
}
