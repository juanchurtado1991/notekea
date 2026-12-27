package app.notekea.chat.domain.frame

/** What a [request] says, and its words for its [thing]: the person's own, or the same in the language of a note. */
internal data class Wording(val thing: String, val request: String) {
    /** Both, each on its own line: the first word of a sentence is no name. */
    fun with(other: Wording): Wording = Wording("$thing\n${other.thing}", "$request\n${other.request}")
}

/**
 * What the model told of the words of a request for one note. Each of [sameWords] pairs a word of the thing with one of
 * the note that is the same in another form, "tomatoes" and "tomato", out of the [askedPairs] it was asked about;
 * [translated] is the request in the note's language, when it is another.
 */
internal data class WordsTold(
    val askedPairs: Set<Pair<String, String>> = emptySet(),
    val sameWords: Set<Pair<String, String>> = emptySet(),
    val translated: Wording? = null
)
