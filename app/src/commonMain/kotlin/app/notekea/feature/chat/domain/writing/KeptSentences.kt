package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.MarkdownCode
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.language.SpokenLanguage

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

    private fun isTranslated(written: String, body: String): Boolean {
        val from = SpokenLanguage.of(body)
        val to = SpokenLanguage.of(written)
        if (from != null && to != null) return from != to
        return isInOtherWords(written, body)
    }

    fun isInOtherWords(written: String, body: String): Boolean {
        val said = wordsOf(body).toSet()
        val words = wordsOf(written)

        return words.isNotEmpty() && words.count { it in said } * KEPT_SHARE < words.size
    }

    private fun wordsOf(text: String): List<String> = TextFolder.words(text, SHORTEST)

    private const val SHORTEST = 4

    private const val KEPT_SHARE = 4

    private const val LEAST_WORDS = 3
    private val SENTENCE_END = Regex("(?<=[.!?])\\s+")
}
