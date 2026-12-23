package app.notekea.core.llm.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * The chat model in memory: [reply] gives each reply, written in [pieces] of the text; [scoreOf] scores a text for
 * the reranker. Every call is kept, and [failure] makes the next ones fail. With [cutsReplies], a reply longer than
 * its options' maxTokens, counted by [tokensOf], is cut there, as the engine cuts it; with [isBounded], a call longer
 * than the model's context fails, as in the engine.
 */
class FakeLlmEngine : LlmEngine {
    val generated = mutableListOf<List<ChatMessage>>()
    val options = mutableListOf<GenerationOptions>()
    var reply: (List<ChatMessage>) -> String = { "" }
    var scoreOf: (query: String, text: String) -> Float = { _, _ -> 0f }
    var pieces = 4
    var cutsReplies = false
    var isBounded = false

    // Four characters a token, as English is on average: enough to test a budget.
    var tokensOf: (String) -> Int = {
        (it.length + 3) / 4
    }
    var failure: LlmError? = null
    var readiness: Outcome<LlmModelInfo, LlmError> = Outcome.Success(LlmModelInfo())

    override fun generate(
        messages: List<ChatMessage>,
        options: GenerationOptions
    ): Flow<String> = flow {
        generated += messages
        this@FakeLlmEngine.options += options

        failure?.let {
            throw LlmException(it)
        }

        val most = readiness.valueOrNull()?.contextTokens ?: LlmModelInfo.DEFAULT_CONTEXT_TOKENS
        val taken = messages.sumOf { tokensOf(it.text) + MESSAGE_TOKENS } + options.maxTokens
        if (isBounded && taken > most) throw LlmException(LlmError.EngineFailed)

        val written = reply(messages)
        val text = if (cutsReplies) cut(written, options.maxTokens) else written
        val size = (text.length / pieces).coerceAtLeast(1)

        text.chunked(size = size).forEach { emit(it) }
    }

    override suspend fun readiness(): Outcome<LlmModelInfo, LlmError> = readiness

    override suspend fun countTokens(text: String): Int = tokensOf(text)

    // The longest start of [text] of at most [most] tokens.
    private fun cut(text: String, most: Int): String = (text.length downTo 0)
        .map { text.take(it) }
        .first {
            tokensOf(it) <= most
        }

    override suspend fun rerank(
        query: String,
        texts: List<String>
    ): Outcome<List<Float>, LlmError> {
        failure?.let {
            return Outcome.Failure(it)
        }

        return Outcome.Success(texts.map { scoreOf(query, it) })
    }

    private companion object {
        const val MESSAGE_TOKENS = 8
    }
}
