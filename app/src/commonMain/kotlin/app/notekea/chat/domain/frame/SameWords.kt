package app.notekea.chat.domain.frame

/**
 * Which words are one word, of pairs of a word of the request and one a note writes. A word is itself. Two only alike
 * ([FrameWords.isAlike]) are one of three things:
 *
 * - the **same**, as "tomatoes" and "tomato": the model wrote one basic form of both (`FrameQuestions.sameWordsOf`);
 * - **apart**, as "Luis" and "Luisa": it wrote two;
 * - **unknown**: it was not asked, or its reply was not read. One may be the other, and nothing is settled by it.
 */
internal class SameWords private constructor(
    private val same: Set<Pair<String, String>>,
    private val apart: Set<Pair<String, String>>
) {
    fun isSame(said: String, written: String): Boolean = said == written || (said to written) in same

    /** Whether [written] is [said], or alike and not known to be another word. */
    fun mayBeSame(said: String, written: String): Boolean =
        FrameWords.isAlike(written, said) && (said to written) !in apart

    operator fun plus(other: SameWords): SameWords = SameWords(same + other.same, apart + other.apart)

    companion object {
        /** Of every two words alike, nothing is known. */
        val UNKNOWN = SameWords(emptySet(), emptySet())

        fun same(pairs: Set<Pair<String, String>>): SameWords = SameWords(pairs, emptySet())

        fun apart(pairs: Set<Pair<String, String>>): SameWords = SameWords(emptySet(), pairs)

        /** Each word of [said] with those of [written] only alike it, to ask about. */
        fun alikeIn(said: Set<String>, written: Set<String>): Set<Pair<String, String>> = said
            .flatMap { word ->
                written.filter { it != word && FrameWords.isAlike(it, word) }.map { word to it }
            }.toSet()
    }
}
