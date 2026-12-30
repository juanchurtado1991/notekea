package app.notekea.feature.chat.domain.writing

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ReplyText

internal object WrittenReply {
    private const val TEMPERATURE = 0.3f

    suspend fun of(
        llmEngine: LlmEngine,
        messages: List<ChatMessage>,
        maxTokens: Int,
        jsonSchema: String? = null
    ): String = ReplyText
        .of(
            llmEngine,
            messages,
            GenerationOptions(maxTokens, TEMPERATURE, jsonSchema = jsonSchema)
        ).trim()
}
