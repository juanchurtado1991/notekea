package app.notekea.core.llm.domain

data class LlmModelInfo(val tier: ModelSize? = null, val contextTokens: Int = DEFAULT_CONTEXT_TOKENS) {
    companion object {
        const val DEFAULT_CONTEXT_TOKENS = 4_096
    }
}
