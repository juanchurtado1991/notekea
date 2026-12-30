package app.notekea.feature.chat.domain

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole

data class ChatExchange(val question: String, val reply: String) {
    fun messages(): List<ChatMessage> = listOf(
        ChatMessage(ChatRole.USER, question),
        ChatMessage(ChatRole.ASSISTANT, reply)
    )
}
