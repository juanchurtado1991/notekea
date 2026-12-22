package app.notekea.core.llm.domain

/** A model's whole reply, its pieces joined. */
object ReplyText {
    /** An [LlmException] reaches the caller as [LlmEngine.generate] throws it. */
    suspend fun of(
        llmEngine: LlmEngine,
        messages: List<ChatMessage>,
        options: GenerationOptions = GenerationOptions()
    ): String = buildString {
        llmEngine
            .generate(messages = messages, options = options)
            .collect { append(it) }
    }
}
