package app.notekea.chat.domain.frame

/** What a [request] says, and its words for its [thing]: the person's own, or the same in the language of a note. */
internal data class SaidWords(val thing: String, val request: String)
