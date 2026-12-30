package app.notekea.feature.chat.domain.context

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmModelInfo

data class ModelProfile(val contextTokens: Int, val loopTokens: Int) {
    companion object {
        // Prompts are capped by reading time (about 1,100 chars/s on Apple silicon), not by the context's size.
        private const val MOST_LOOP_TOKENS = 8_192

        fun of(info: LlmModelInfo?): ModelProfile {
            val context = info?.contextTokens ?: LlmModelInfo.DEFAULT_CONTEXT_TOKENS

            return ModelProfile(context, context.coerceAtMost(MOST_LOOP_TOKENS))
        }

        suspend fun of(llmEngine: LlmEngine): ModelProfile = of(llmEngine.readiness().valueOrNull())
    }
}
