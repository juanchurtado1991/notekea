package app.notekea.feature.chat.domain.frame

internal class SameWords private constructor(
    private val same: Set<Pair<String, String>>,
    private val apart: Set<Pair<String, String>>
) {
    fun isSame(said: String, written: String): Boolean = said == written || (said to written) in same

    fun mayBeSame(said: String, written: String): Boolean =
        FrameWords.isAlike(written, said) && (said to written) !in apart

    operator fun plus(other: SameWords): SameWords = SameWords(same + other.same, apart + other.apart)

    companion object {
        val UNKNOWN = SameWords(emptySet(), emptySet())

        fun same(pairs: Set<Pair<String, String>>): SameWords = SameWords(pairs, emptySet())

        fun apart(pairs: Set<Pair<String, String>>): SameWords = SameWords(emptySet(), pairs)

        fun alikeIn(said: Set<String>, written: Set<String>): Set<Pair<String, String>> = said
            .flatMap { word ->
                written.filter { it != word && FrameWords.isAlike(it, word) }.map { word to it }
            }.toSet()
    }
}
