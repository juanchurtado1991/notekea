package app.notekea.core.llm.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.flow.Flow

/** The local chat model and its reranker. The model loads on the first call and is released after some idle minutes. */
interface LlmEngine {
    /**
     * The reply to [messages], piece by piece. Cancelling the collector stops the model; a failure is an
     * [LlmException].
     */
    fun generate(
        messages: List<ChatMessage>,
        options: GenerationOptions = GenerationOptions()
    ): Flow<String>

    /** By the model's own tokenizer; an estimate from the length when no model can be loaded. */
    suspend fun countTokens(text: String): Int

    /** The model in use, or why none can answer now; loads nothing. */
    suspend fun readiness(): Outcome<LlmModelInfo, LlmError>

    /** The reranker's score of each of [texts] for [query], in order; higher is better. */
    suspend fun rerank(query: String, texts: List<String>): Outcome<List<Float>, LlmError>
}
