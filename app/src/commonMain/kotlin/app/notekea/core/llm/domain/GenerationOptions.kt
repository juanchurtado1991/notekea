package app.notekea.core.llm.domain

data class GenerationOptions(
    val maxTokens: Int = DEFAULT_MAX_TOKENS,
    val temperature: Float = DEFAULT_TEMPERATURE,
    val seed: Int = DEFAULT_SEED,
    val jsonSchema: String? = null
) {
    companion object {
        const val DEFAULT_MAX_TOKENS = 256
        const val DEFAULT_SEED = 42

        const val DEFAULT_TEMPERATURE = 0.2f
    }
}
