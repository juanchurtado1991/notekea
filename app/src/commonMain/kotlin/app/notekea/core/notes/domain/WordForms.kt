package app.notekea.core.notes.domain

/** How the languages read their words: "Häuser" as "Haus", in German. */
fun interface WordForms {
    /** What reads words in the languages [texts] are written in. */
    fun readerOf(texts: List<String>): WordReader
}
