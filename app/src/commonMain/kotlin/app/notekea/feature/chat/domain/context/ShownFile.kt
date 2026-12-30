package app.notekea.feature.chat.domain.context

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LongText

internal object ShownFile {
    private const val FOUND_TOKENS = 1_100

    private const val LEAST_SHARE = 8

    suspend fun of(file: String, fixed: String, replyTokens: Int, tokens: Int, llmEngine: LlmEngine): String {
        val free = tokens - llmEngine.countTokens(fixed) - replyTokens - FOUND_TOKENS
        val room = free.coerceAtLeast(tokens / LEAST_SHARE)
        return LongText.cut(file, room, llmEngine)
    }

    suspend fun keptFor(beside: Int, llmEngine: LlmEngine, file: String?): Int {
        if (file == null) return 0
        val most = ModelProfile.of(llmEngine).contextTokens
        val size = llmEngine.countTokens(file)
        return if (size + beside <= most) 0 else size.coerceAtMost(most / LEAST_SHARE)
    }
}
