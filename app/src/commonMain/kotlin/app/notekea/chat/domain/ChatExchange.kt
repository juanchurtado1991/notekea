package app.notekea.chat.domain

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

/** A question asked earlier in the chat and the start of its [reply], so a follow-up knows what "it" was. */
data class ChatExchange(
    val question: String,
    val reply: String
) {
    /** The exchange as the model reads it again: the question, then the reply. */
    fun messages(): List<ChatMessage> = listOf(
        ChatMessage(ChatRole.USER, question),
        ChatMessage(ChatRole.ASSISTANT, reply)
    )
}
