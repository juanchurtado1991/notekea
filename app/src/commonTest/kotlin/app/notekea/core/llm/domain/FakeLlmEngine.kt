package app.notekea.core.llm.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * The chat model in memory: [reply] gives each reply, written in [pieces] of the text; [scoreOf] scores a text for
 * the reranker. Every call is kept, and [failure] makes the next ones fail. With [cutsReplies], a reply longer than
 * its options' maxTokens, counted by [tokensOf], is cut there, as the engine cuts it.
 */
class FakeLlmEngine : LlmEngine {
    val generated = mutableListOf<List<ChatMessage>>()
    val options = mutableListOf<GenerationOptions>()
    var reply: (List<ChatMessage>) -> String = { "" }
    var scoreOf: (query: String, text: String) -> Float = { _, _ -> 0f }
    var pieces = 4
    var cutsReplies = false

    // Four characters a token, as English is on average: enough to test a budget.
    var tokensOf: (String) -> Int = {
        (it.length + 3) / 4
    }
    var failure: LlmError? = null
    var readiness: Outcome<LlmModelInfo, LlmError> =
        Outcome.Success(value = LlmModelInfo(isSmall = false))

    override fun generate(
        messages: List<ChatMessage>,
        options: GenerationOptions
    ): Flow<String> = flow {
        generated += messages
        this@FakeLlmEngine.options += options

        failure?.let {
            throw LlmException(error = it)
        }

        val written = reply(messages)
        val text = if (cutsReplies) cut(text = written, most = options.maxTokens) else written
        val size = (text.length / pieces).coerceAtLeast(minimumValue = 1)

        text.chunked(size = size).forEach { emit(value = it) }
    }

    override suspend fun readiness(): Outcome<LlmModelInfo, LlmError> = readiness

    override suspend fun countTokens(text: String): Int = tokensOf(text)

    // The longest start of [text] of at most [most] tokens.
    private fun cut(text: String, most: Int): String = (text.length downTo 0)
        .map { text.take(n = it) }
        .first {
            tokensOf(it) <= most
        }

    override suspend fun rerank(
        query: String,
        texts: List<String>
    ): Outcome<List<Float>, LlmError> {
        failure?.let {
            return Outcome.Failure(error = it)
        }

        return Outcome.Success(value = texts.map { scoreOf(query, it) })
    }
}
