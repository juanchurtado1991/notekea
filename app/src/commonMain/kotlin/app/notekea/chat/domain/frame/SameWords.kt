package app.notekea.chat.domain.frame

/**
 * Which words are one word, of pairs of a word of the request and one a note writes. A word is itself. Of two only
 * alike ([FrameWords.isAlike]), the model writes the basic form (`FrameQuestions.sameWordsOf`): with one form they are
 * the [same], "tomatoes" and "tomato"; with two they are [apart], "Luis" and "Luisa". Of any other pair it is unknown.
 */
internal class SameWords(
    private val same: Set<Pair<String, String>> = emptySet(),
    private val apart: Set<Pair<String, String>> = emptySet()
) {
    fun isSame(said: String, written: String): Boolean = said == written || (said to written) in same

    /** Whether [written] is [said], or alike and not known to be another word. */
    fun mayBeSame(said: String, written: String): Boolean =
        FrameWords.isAlike(written, said) && (said to written) !in apart

    operator fun plus(other: SameWords): SameWords = SameWords(same + other.same, apart + other.apart)

    companion object {
        /** Each word of [said] with those of [written] only alike it, to ask about. */
        fun alikeIn(said: Set<String>, written: Set<String>): Set<Pair<String, String>> = said
            .flatMap { word ->
                written.filter { it != word && FrameWords.isAlike(it, word) }.map { word to it }
            }.toSet()
    }
}
