package app.notekea.chat.domain.frame

/**
 * What the model told of the words of a request for one note. [sameWords] are those of the thing with one of the note
 * of the same basic form, out of the [askedPairs] it was asked the forms of; [translated] is the request in the note's
 * language, when it is another.
 */
internal data class WordsTold(
    val askedPairs: Set<Pair<String, String>> = emptySet(),
    val sameWords: SameWords = SameWords.UNKNOWN,
    val translated: Wording? = null
)
