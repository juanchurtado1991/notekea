package app.notekea.core.notes.domain

/** Tells which words look alike in some languages, wide on purpose: "casas" and "caso" both look like "casa". */
fun interface WordReader {
    /** What each language makes of [word] without its ending; two words that share one look alike. */
    fun formsOf(word: String): Set<String>
}
