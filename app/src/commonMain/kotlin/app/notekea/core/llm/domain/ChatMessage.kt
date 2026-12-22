package app.notekea.core.llm.domain

data class ChatMessage(
    val role: ChatRole,
    val text: String
)
