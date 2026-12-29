package app.notekea.core.llm.domain

import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * A long [text], as a file sent with a request, that the calls made while it is in their context may hold: each prompt
 * with it whole is given as it is when it fits what a call takes, else with the start of it that does, said to be cut.
 * [ReplyText] applies it, so a call need not know of it.
 */
class LongText private constructor(private val text: String) : AbstractCoroutineContextElement(LongText) {
    /** [messages] as a call that replies in [replyTokens] at most takes them. */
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
        /** Said where a text was cut to fit what can be read. */
        const val CUT = "\n(Cut here, to keep within what can be read.)"

        // The chat template's own tokens around the messages, and what a count of the parts apart may miss.
        private const val MARGIN_TOKENS = 64

        /** The context of the calls that may hold [text]; an empty one with none. */
        fun of(text: String?): CoroutineContext = text
            ?.trim()
            ?.ifEmpty { null }
            ?.let { LongText(it) }
            ?: EmptyCoroutineContext

        /** [text] when it has [room] tokens at most, else its start that does, said to be cut. */
        suspend fun cut(text: String, room: Int, llmEngine: LlmEngine): String {
            val start = startOf(text, room, llmEngine)
            return if (start.length < text.length) start + CUT else text
        }

        /** The start of [text] of at most [room] tokens; [text] itself when it has no more. */
        tailrec suspend fun startOf(text: String, room: Int, llmEngine: LlmEngine): String {
            val size = llmEngine.countTokens(text)
            if (size <= room) return text
            val length = (text.length.toLong() * room / size).toInt()
            return startOf(text.take(length), room, llmEngine)
        }
    }
}
