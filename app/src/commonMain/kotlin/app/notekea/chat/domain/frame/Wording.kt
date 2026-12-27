package app.notekea.chat.domain.frame

/** What a [request] says, and its words for its [thing]: the person's own, or the same in the language of a note. */
internal data class Wording(val thing: String, val request: String) {
    /** Both, each on its own line: the first word of a sentence is no name. */
    fun with(other: Wording): Wording = Wording("$thing\n${other.thing}", "$request\n${other.request}")
}

