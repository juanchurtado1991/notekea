package app.notekea.feature.chat.domain.conversation

import app.notekea.feature.chat.domain.ChatTurn

data class Conversation(
    val turns: List<ChatTurn> = emptyList(),
    val summary: String? = null,
    val compacted: Int = 0
) {
    fun last(count: Int): Conversation {
        val left = (turns.size - count).coerceAtLeast(0)

        return copy(turns.drop(left), compacted = (compacted - left).coerceAtLeast(0))
    }
}
