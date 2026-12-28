package app.notekea.chat.domain.writing

import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.core.domain.markdown.MarkdownCode
import app.notekea.core.notes.domain.TextFolder

/**
 * The sentences of a note a rewrite left out: those the new text writes fewer than half the words of. A rewrite into
 * another language is not checked this way.
 */
internal object KeptSentences {
    fun lostIn(written: String, body: String): List<String> {
        if (isTranslated(written, body)) return emptyList()

        val kept = wordsOf(written).toSet()

        return MarkdownCode
            .linesOutsideFences(body)
            .flatMap { it.split(SENTENCE_END) }
            .map { it.trim() }
            .filter { sentence ->
                val words = wordsOf(sentence)

                val written = words.count {
                    it in kept
                }

                words.size >= LEAST_WORDS && written * 2 < words.size
            }
    }

    // By the languages of the two texts; where one is not told, by the words: a translation keeps little but names of
    // the note's, and a rewrite, however much it leaves out, is written with them.
    private fun isTranslated(written: String, body: String): Boolean {
        val from = SpokenLanguage.of(body)
        val to = SpokenLanguage.of(written)
        if (from != null && to != null) return from != to
        return isInOtherWords(written, body)
    }

    /** Whether [written] has few of [body]'s words, as a translation has: no line of one can be found in the other. */
    fun isInOtherWords(written: String, body: String): Boolean {
        val said = wordsOf(body).toSet()
        val words = wordsOf(written)

        return words.isNotEmpty() && words.count { it in said } * KEPT_SHARE < words.size
    }

    // A sentence's words, folded, of four letters or more: the ones a rewrite has no reason to change.
    private fun wordsOf(text: String): List<String> = TextFolder.words(
        text,
        SHORTEST
    )

    private const val SHORTEST = 4

    // Under one word in four the note's own, a text is no rewrite in its language.
    private const val KEPT_SHARE = 4

    // A sentence of three such words or more: a running header ("Contract Page 2 of 13") is no sentence to keep.
    private const val LEAST_WORDS = 3
    private val SENTENCE_END = Regex("(?<=[.!?])\\s+")
}
