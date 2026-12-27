package app.notekea.chat.domain.frame

/**
 * What a [request] says, and its words for its [thing]: the person's own, or the same in the language of a note. Each
 * of [sameWords] pairs a word of the thing with one of a note, which the model said is the same in another form:
 * "tomatoes" and "tomato".
 */
internal data class SaidWords(
    val thing: String,
    val request: String,
    val sameWords: Set<Pair<String, String>> = emptySet()
) {
    /** What both say, each on its own line: the first word of a sentence is no name. */
    fun with(other: SaidWords): SaidWords =
        SaidWords("$thing\n${other.thing}", "$request\n${other.request}", sameWords + other.sameWords)
}
