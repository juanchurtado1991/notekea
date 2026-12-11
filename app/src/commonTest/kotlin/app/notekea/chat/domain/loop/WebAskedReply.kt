package app.notekea.chat.domain.loop

import app.notekea.core.llm.domain.ChatMessage

/** The web question's yes as a model writes it: the request's own words that ask for the web, then the answer. */
object WebAskedReply {
    fun yesOf(messages: List<ChatMessage>): String {
        val words = messages
            .last()
            .text
            .removePrefix(prefix = "Request: ")
            .take(n = 60)
            .replace("\"", "\\\"")

        return """{"words":"$words","web":"yes"}"""
    }
}
