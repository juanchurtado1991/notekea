package app.notekea.chat.domain.turn

import app.notekea.chat.domain.understand.AskedChange
import app.notekea.core.llm.domain.ChatMessage

/** The reading of a request as a model writes it (`RequestReader`). */
object ReadingReply {
    /** How the question starts, to tell it from the turn's others. */
    const val ASKED = "You read what a person's message to their notes app asks for"

    /** A request that asks for the web in its own words, the whole of it copied, and for [changes]. */
    fun webOf(messages: List<ChatMessage>, vararg changes: AskedChange): String {
        val said = messages.last().text.removePrefix(prefix = "Request: ")

        return of(
            changes = changes,
            web = said.take(n = 60)
        )
    }

    /** One that asks for [changes], and copies [web], [short] and [time] as its words for them. */
    fun of(
        vararg changes: AskedChange,
        web: String = "",
        short: String = "",
        time: String = ""
    ): String {
        val words = web.replace("\"", "\\\"").replace("\n", "\\n")
        val names = changes.joinToString(separator = ",") { "\"${it.written}\"" }
        return """{"web":"$words","changes":[$names],"short":"$short","place":"","when":"$time"}"""
    }
}
