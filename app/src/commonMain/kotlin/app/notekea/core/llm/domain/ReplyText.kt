package app.notekea.core.llm.domain

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

object ReplyText {
    suspend fun of(
        llmEngine: LlmEngine,
        messages: List<ChatMessage>,
        options: GenerationOptions = GenerationOptions()
    ): String = buildString {
        piecesOf(llmEngine, messages, options).collect { append(it) }
    }

    fun piecesOf(llmEngine: LlmEngine, messages: List<ChatMessage>, options: GenerationOptions): Flow<String> = flow {
        val long = currentCoroutineContext()[LongText]
        val fitted = long?.fitted(llmEngine, messages, options.maxTokens) ?: messages
        emitAll(llmEngine.generate(fitted, options))
    }
}
