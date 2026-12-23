package app.notekea.core.llm.domain

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** A model's reply, whole or as it is written; a [LongText] of the caller's context is cut to its prompt's room. */
object ReplyText {
    /** An [LlmException] reaches the caller as [LlmEngine.generate] throws it. */
    suspend fun of(
        llmEngine: LlmEngine,
        messages: List<ChatMessage>,
        options: GenerationOptions = GenerationOptions()
    ): String = buildString {
        piecesOf(llmEngine, messages, options).collect { append(it) }
    }

    /** The reply's pieces, joined as they come. */
    fun piecesOf(llmEngine: LlmEngine, messages: List<ChatMessage>, options: GenerationOptions): Flow<String> = flow {
        val long = currentCoroutineContext()[LongText]
        val fitted = long?.fitted(llmEngine, messages, options.maxTokens) ?: messages
        emitAll(llmEngine.generate(fitted, options))
    }
}
