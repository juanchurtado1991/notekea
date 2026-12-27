package app.notekea.chat.domain.frame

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
