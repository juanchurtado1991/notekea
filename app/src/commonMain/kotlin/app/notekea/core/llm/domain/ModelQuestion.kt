package app.notekea.core.llm.domain

import app.notekea.core.domain.Outcome

/**
 * A short question to the model whose failure the asker answers for itself: the reply, or null when the model
 * failed ([outcomeOf] when the asker tells why). Under a JSON schema it is written at temperature 0 unless the asker
 * wants other answers each time.
 */
object ModelQuestion {
    /** The model's whole reply to [messages] written with [options], or why the model failed. */
    suspend fun outcomeOf(
        llmEngine: LlmEngine,
        messages: List<ChatMessage>,
        options: GenerationOptions
    ): Outcome<String, LlmError> = try {
        Outcome.Success(
            ReplyText.of(llmEngine, messages, options)
        )
    } catch (failed: LlmException) {
        Outcome.Failure(failed.error)
    }

    /** The model's whole reply to [messages] written with [options], or null when the model failed. */
    suspend fun replyOf(
        llmEngine: LlmEngine,
        messages: List<ChatMessage>,
        options: GenerationOptions
    ): String? = outcomeOf(
        llmEngine,
        messages,
        options
    ).valueOrNull()

    /** The reply to [messages] under [schema] in [maxTokens] at most, at [temperature]; null when the model failed. */
    suspend fun jsonOf(
        llmEngine: LlmEngine,
        messages: List<ChatMessage>,
        maxTokens: Int,
        schema: String,
        temperature: Float = 0f
    ): String? = replyOf(
        llmEngine,
        messages,
        GenerationOptions(
            maxTokens,
            temperature,
            jsonSchema = schema
        )
    )
}
