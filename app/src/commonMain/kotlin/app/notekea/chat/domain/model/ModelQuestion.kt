package app.notekea.chat.domain.model

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText

/**
 * A short question to the model whose failure the asker answers for itself: the reply, or null when the model
 * failed. Under a JSON schema it is written at temperature 0, and read as the fields of one flat object.
 */
internal object ModelQuestion {
    /** The model's whole reply to [messages] written with [options], or null when the model failed. */
    suspend fun replyOf(
        llmEngine: LlmEngine,
        messages: List<ChatMessage>,
        options: GenerationOptions
    ): String? = try {
        ReplyText.of(llmEngine = llmEngine, messages = messages, options = options)
    } catch (_: LlmException) {
        null
    }

    /** The reply to [messages] under [schema] in [maxTokens] at most, at temperature 0; null when the model failed. */
    suspend fun jsonOf(
        llmEngine: LlmEngine,
        messages: List<ChatMessage>,
        maxTokens: Int,
        schema: String
    ): String? = replyOf(
        llmEngine = llmEngine,
        messages = messages,
        options = GenerationOptions(maxTokens = maxTokens, temperature = 0f, jsonSchema = schema)
    )

    /** The fields of [jsonOf]'s reply; null when the model failed or wrote no object [modelJson] reads. */
    suspend fun fieldsOf(
        llmEngine: LlmEngine,
        modelJson: ModelJson,
        messages: List<ChatMessage>,
        maxTokens: Int,
        schema: String
    ): Map<String, String>? {
        val json = jsonOf(
            llmEngine = llmEngine,
            messages = messages,
            maxTokens = maxTokens,
            schema = schema
        ) ?: return null

        return modelJson.fields(json = json)
    }
}
