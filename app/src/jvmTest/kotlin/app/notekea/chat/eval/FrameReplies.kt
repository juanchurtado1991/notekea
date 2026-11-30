package app.notekea.chat.eval

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmModelInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.concurrent.ConcurrentHashMap

/** The model's replies to one frame's questions, kept as they are written, by [FrameSnapshots.keyOf]. */
internal class RecordedReplies(private val engine: LlmEngine) : LlmEngine by engine {
    val replies: MutableMap<String, String> = ConcurrentHashMap()

    override fun generate(
        messages: List<ChatMessage>,
        options: GenerationOptions
    ): Flow<String> = flow {
        val written = StringBuilder()

        engine.generate(messages = messages, options = options).collect {
            written.append(it)
            emit(value = it)
        }

        replies[FrameSnapshots.keyOf(messages = messages, options = options)] = written.toString()
    }
}

/**
 * The recorded [replies] given back, with no model: a question that has none is [missing], the frame asking
 * something new, and gets an empty reply.
 */
internal class ReplayedReplies(private val replies: Map<String, String>) : LlmEngine {
    val missing = mutableListOf<String>()

    override fun generate(
        messages: List<ChatMessage>,
        options: GenerationOptions
    ): Flow<String> = flow {
        val key = FrameSnapshots.keyOf(messages = messages, options = options)
        val reply = replies[key]
        if (reply == null) missing += messages.last().text.take(n = SHOWN) else emit(value = reply)
    }

    override suspend fun countTokens(text: String): Int = (text.length + 3) / 4

    override suspend fun readiness(): Outcome<LlmModelInfo, LlmError> =
        Outcome.Success(value = LlmModelInfo(isSmall = false))

    override suspend fun rerank(
        query: String,
        texts: List<String>
    ): Outcome<List<Float>, LlmError> = Outcome.Success(value = texts.map { 0f })

    private companion object {
        const val SHOWN = 120
    }
}
