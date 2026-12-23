package app.notekea.chat.domain.turn

import app.notekea.chat.domain.understand.AskedChange
import app.notekea.core.llm.domain.ChatMessage

/** The reading of a request as a model writes it (`RequestReader`). */
object ReadingReply {
    /** How the question starts, to tell it from the turn's others. */
    const val ASKED = "You read what a person's message to their notes app asks for"

    /** A request in [language] that asks for the web in its own words, the whole of it copied, and for [changes]. */
    fun webOf(messages: List<ChatMessage>, vararg changes: AskedChange, language: String = ""): String {
        val said = messages.last().text.removePrefix("Request: ")

        return of(
            changes = changes,
            web = said.take(60),
            language = language
        )
    }

    /**
     * One that asks for [changes], and copies [web], [short] and [time] as its words for them, [days] their codes. Its reply is to be in
     * [language], empty when it does not tell.
     */
    fun of(
        vararg changes: AskedChange,
        web: String = "",
        short: String = "",
        time: String = "",
        days: List<String> = emptyList(),
        language: String = ""
    ): String {
        val words = web.replace("\"", "\\\"").replace("\n", "\\n")
        val names = changes.joinToString(",") { "\"${it.written}\"" }
        val codes = days.joinToString(",") { "\"$it\"" }
        val told = """"when":"$time","days":[$codes],"language":"$language""""
        return """{"web":"$words","changes":[$names],"short":"$short","place":"",$told}"""
    }
}
