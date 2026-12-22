package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.ChatTurn

/**
 * A vault's chat: its [turns], oldest first, and the [summary] of the first [compacted] of them, given in their place.
 */
data class Conversation(
    val turns: List<ChatTurn> = emptyList(),
    val summary: String? = null,
    val compacted: Int = 0
) {
    /** Its last [count] turns, the summary still standing for the ones before. */
    fun last(count: Int): Conversation {
        val left = (turns.size - count).coerceAtLeast(0)

        return copy(
            turns.drop(left),
            compacted = (compacted - left).coerceAtLeast(0)
        )
    }
}
