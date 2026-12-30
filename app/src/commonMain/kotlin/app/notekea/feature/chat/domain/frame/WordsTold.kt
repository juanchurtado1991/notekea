package app.notekea.feature.chat.domain.frame

internal data class WordsTold(
    val askedPairs: Set<Pair<String, String>> = emptySet(),
    val sameWords: SameWords = SameWords.UNKNOWN,
    val translated: Wording? = null
)
