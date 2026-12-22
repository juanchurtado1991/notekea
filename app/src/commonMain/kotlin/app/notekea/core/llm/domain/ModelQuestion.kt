package app.notekea.core.llm.domain

import app.notekea.core.domain.Outcome

/**
 * A short question to the model whose failure the asker handles. Under a JSON schema it runs at temperature 0 unless
 * asked otherwise.
 */
object ModelQuestion {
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

    suspend fun replyOf(
        llmEngine: LlmEngine,
        messages: List<ChatMessage>,
        options: GenerationOptions
    ): String? = outcomeOf(
        llmEngine,
        messages,
        options
    ).valueOrNull()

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
