package app.notekea.core.llm.domain

import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

class LongText private constructor(private val text: String) : AbstractCoroutineContextElement(LongText) {
    suspend fun fitted(llmEngine: LlmEngine, messages: List<ChatMessage>, replyTokens: Int): List<ChatMessage> {
        val places = messages.sumOf { it.text.split(text).size - 1 }
        if (places == 0) return messages

        val most = (llmEngine.readiness().valueOrNull() ?: LlmModelInfo()).contextTokens - replyTokens - MARGIN_TOKENS
        if (llmEngine.countTokens(textOf(messages)) <= most) return messages

        val room = most - llmEngine.countTokens(textOf(replacedIn(messages, CUT)))
        val start = startOf(text, room.coerceAtLeast(0) / places, llmEngine)
        return replacedIn(messages, start + CUT)
    }

    private fun replacedIn(messages: List<ChatMessage>, shown: String): List<ChatMessage> =
        messages.map { it.copy(text = it.text.replace(text, shown)) }

    private fun textOf(messages: List<ChatMessage>): String = messages.joinToString("\n") { it.text }

    companion object Key : CoroutineContext.Key<LongText> {
        const val CUT = "\n(Cut here, to keep within what can be read.)"

        private const val MARGIN_TOKENS = 64

        fun of(text: String?): CoroutineContext = text
            ?.trim()
            ?.ifEmpty { null }
            ?.let { LongText(it) }
            ?: EmptyCoroutineContext

        suspend fun cut(text: String, room: Int, llmEngine: LlmEngine): String {
            val start = startOf(text, room, llmEngine)
            return if (start.length < text.length) start + CUT else text
        }

        tailrec suspend fun startOf(text: String, room: Int, llmEngine: LlmEngine): String {
            val size = llmEngine.countTokens(text)
            if (size <= room) return text
            val length = (text.length.toLong() * room / size).toInt()
            return startOf(text.take(length), room, llmEngine)
        }
    }
}
