package app.notekea.core.llm.domain

import app.notekea.core.common.Outcome
import kotlinx.coroutines.flow.Flow

interface LlmEngine {
    /** Cancelling the collector stops the model; failures are LlmException. */
    fun generate(messages: List<ChatMessage>, options: GenerationOptions = GenerationOptions()): Flow<String>

    suspend fun countTokens(text: String): Int

    suspend fun readiness(): Outcome<LlmModelInfo, LlmError>

    suspend fun rerank(query: String, texts: List<String>): Outcome<List<Float>, LlmError>
}
