package app.notekea.core.notes.domain.index

import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.MarkdownSyntax

data class PassageSnippet(
    val text: String,
    val highlight: IntRange,
    val keywords: List<IntRange> = emptyList()
) {
    companion object {
        fun of(
            passage: String,
            words: Set<String>,
            normalized: (String) -> String = String::lowercase,
            plain: (String) -> String = { it },
            scores: (String) -> Int = { sharedWords(normalized(it), words) }
        ): PassageSnippet {
            val text = withoutHeadings(lines = passage.lines())
                .map(transform = plain)
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .trim()

            val sentences = SENTENCE
                .findAll(input = text)
                .map { it.range }
                .toList()
                .ifEmpty { listOf(text.indices) }

            val best = sentences.maxBy { range -> scores(text.substring(range)) }

            return PassageSnippet(
                text,
                best,
                keywordsIn(text, best, words, normalized)
            )
        }

        fun wordsOf(text: String): Set<String> = WORD
            .findAll(text.lowercase())
            .map { it.value }
            .toSet()

        private fun withoutHeadings(lines: List<String>): List<String> {
            val fences = FenceTracker()
            return lines.filterNot { isHeading(it, fences) }
        }

        private fun isHeading(line: String, fences: FenceTracker): Boolean {
            val isCode = fences.read(line)
            return !isCode && MarkdownSyntax.HEADING.matches(line)
        }

        private fun keywordsIn(
            text: String,
            sentence: IntRange,
            words: Set<String>,
            normalized: (String) -> String
        ): List<IntRange> {
            val shared = WORD
                .findAll(input = text.substring(sentence))
                .filter {
                    normalized(it.value) in words
                }.map {
                    (it.range.first + sentence.first)..(it.range.last + sentence.first) to
                        normalized(it.value)
                }.toList()

            val longest = shared
                .map { it.second }
                .distinct()
                .sortedByDescending { it.length }
                .take(MAX_KEYWORDS)

            return shared
                .filter {
                    it.second in longest
                }.map { it.first }
        }

        private fun sharedWords(sentence: String, words: Set<String>): Int = WORD.findAll(input = sentence).count {
            it.value in words
        }

        private const val MAX_KEYWORDS = 3

        /** A sentence ends at its marks before a space or the end, so "3.500" and "v2.1" stay whole. */
        internal val SENTENCE = Regex(".+?(?:[.!?]+(?=\\s|$)|$)")
        private val WORD = Regex("\\p{L}{3,}")
    }
}
