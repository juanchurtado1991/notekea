package app.notekea.chat.eval

import app.notekea.ai.domain.ModelSize

/**
 * The model files the evaluations run on, by size, in the folder Gradle passes as `notekea.chat.models`. One place,
 * so a model changed for a measurement is changed for every evaluation; slots, the default size and the GPU stay in
 * each test, as they change its scores.
 */
object EvalModels {
    const val RERANKER_FILE = "bge-reranker-v2-m3-Q4_K_M.gguf"

    val FILES = mapOf(
        ModelSize.SMALL to "gemma-4-E2B-it-qat-UD-Q4_K_XL.gguf",
        ModelSize.MEDIUM to "gemma-4-E4B-it-qat-UD-Q4_K_XL.gguf",
        ModelSize.LARGE to "gemma-4-12B-it-qat-UD-Q4_K_XL.gguf"
    )
}
