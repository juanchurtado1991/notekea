package app.notekea.feature.chat.domain.conversation

import app.notekea.core.common.Outcome
import app.notekea.feature.chat.domain.ChatExchange
import app.notekea.feature.chat.domain.ChatTurn
import app.notekea.feature.chat.domain.CompactChatUseCase

class ConversationMemory(private val compactChat: CompactChatUseCase) {
    fun historyOf(conversation: Conversation): List<ChatExchange> {
        val earlier = conversation.summary?.let { ChatExchange(EARLIER, it) }
        val before = remembered(conversation)
        val recent = before.takeLast(TURNS)
        val start = before.take((before.size - TURNS).coerceIn(0, 1))
        return listOfNotNull(earlier) + exchangesOf(start + recent)
    }

    /** The last answer counts cut like the others: counted whole, it would keep a compacted memory full. */
    fun usageOf(conversation: Conversation): Float {
        val used = conversation
            .summary
            .orEmpty()
            .length + remembered(conversation = conversation).sumOf { exchangeOf(it).size }

        return used.toFloat() / BUDGET_CHARS
    }

    suspend fun compact(conversation: Conversation): Conversation {
        val older = remembered(conversation = conversation).dropLast(KEPT)
        if (older.isEmpty()) return conversation

        val compacted = compactChat(older.map { exchangeOf(it) }, conversation.summary)

        val replaced = conversation
            .summary
            .orEmpty()
            .length + older.sumOf { exchangeOf(it).size }

        val written = (compacted as? Outcome.Success)?.value?.takeIf { it.isNotBlank() } ?: return conversation
        val shorter = within(written, replaced) ?: return conversation

        return conversation.copy(
            summary = shorter,
            compacted = conversation.turns.indexOfLast {
                it === older.last()
            } + 1
        )
    }

    // A summary must never fill more memory than what it replaces.
    private fun within(text: String, chars: Int): String? {
        if (text.length <= chars) return text
        val cut = text.take(chars)
        val end = cut.lastIndexOfAny(SENTENCE_ENDS)
        return if (end > 0) cut.take(end + 1) else null
    }

    private fun remembered(conversation: Conversation): List<ChatTurn> = conversation
        .turns
        .drop(n = conversation.compacted)
        .filter { repliedOf(it).isNotBlank() }

    private fun repliedOf(turn: ChatTurn, isLast: Boolean = false): String {
        val said = if (isLast) turn.answer else turn.answer.take(REPLY_CHARS)

        val did = TurnRecord
            .of(turn)
            ?.take(n = RECORD_CHARS)
            .orEmpty()

        return listOf(said, did).filter { it.isNotBlank() }.joinToString("\n")
    }

    private fun exchangesOf(turns: List<ChatTurn>): List<ChatExchange> = turns.mapIndexed { index, turn ->
        exchangeOf(turn, index == turns.lastIndex)
    }

    private fun exchangeOf(turn: ChatTurn, isLast: Boolean = false) = ChatExchange(
        turn.question,
        repliedOf(turn, isLast)
    )

    private val ChatExchange.size: Int get() = question.length + reply.length

    companion object {
        const val TURNS = 4

        private val SENTENCE_ENDS = charArrayOf('.', '!', '?')
        private const val KEPT = 2
        private const val REPLY_CHARS = 400
        private const val RECORD_CHARS = 900
        private const val BUDGET_CHARS = 6_000
        private const val EARLIER = "(Earlier in this chat)"
    }
}
