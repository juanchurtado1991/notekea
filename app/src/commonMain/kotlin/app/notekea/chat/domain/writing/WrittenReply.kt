package app.notekea.chat.domain.writing

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ReplyText

/** What the model writes for a note, trimmed: a little freer than an answer, which says only what the notes say. */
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
