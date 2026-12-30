package app.notekea.feature.chat.domain.turn

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.feature.chat.domain.understand.AskedChange

object ReadingReply {
    const val ASKED = "You read what a person's message to their notes app asks for"

    fun webOf(messages: List<ChatMessage>, vararg changes: AskedChange): String {
        val said = messages.last().text.removePrefix("Request: ")

        return of(changes = changes, web = said.take(60))
    }

    fun of(
        vararg changes: AskedChange,
        web: String = "",
        short: String = "",
        time: String = ""
    ): String {
        val words = web.replace("\"", "\\\"").replace("\n", "\\n")
        val names = changes.joinToString(",") { "\"${it.written}\"" }
        return """{"web":"$words","changes":[$names],"short":"$short","place":"","when":"$time"}"""
    }
}
