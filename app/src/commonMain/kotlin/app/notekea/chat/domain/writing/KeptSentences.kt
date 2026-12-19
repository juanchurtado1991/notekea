package app.notekea.chat.domain.writing

import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.notes.domain.TextFolder

/**
 * The sentences of a note a rewrite left out: those whose words the new text writes fewer than half of. "Mornings in
 * Lisbon taste like this too." went from Café con leche made a recipe, and no check of marks or figures saw it (the
 * held-out 16, 2026-12-11). A rewrite into another language keeps no words, and is not read so.
 */
internal object KeptSentences {
    fun lostIn(written: String, body: String): List<String> {
        val language = SpokenLanguage.of(text = body)

        val writtenIn = SpokenLanguage.of(text = written)

        val isTranslated =
            language != null &&
                writtenIn != null &&
                writtenIn != language

        if (isTranslated) return emptyList()

        val kept = wordsOf(text = written).toSet()
        val fences = FenceTracker()

        return body
            .lines()
            .filterNot { fences.read(text = it) }
            .flatMap { it.split(SENTENCE_END) }
            .map { it.trim() }
            .filter { sentence ->
                val words = wordsOf(text = sentence)

                val written = words.count {
                    it in kept
                }

                words.size >= LEAST_WORDS && written * 2 < words.size
            }
    }

    // A sentence's words, folded, of four letters or more: the ones a rewrite has no reason to change.
    private fun wordsOf(text: String): List<String> = WORD
        .findAll(input = TextFolder.fold(text = text))
        .map { it.value }
        .filter { it.length >= SHORTEST }
        .toList()

    private const val SHORTEST = 4

    // A sentence of three such words or more: a running header ("Contract Page 2 of 13") is no sentence to keep.
    private const val LEAST_WORDS = 3
    private val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")
    private val SENTENCE_END = Regex(pattern = "(?<=[.!?])\\s+")
}
