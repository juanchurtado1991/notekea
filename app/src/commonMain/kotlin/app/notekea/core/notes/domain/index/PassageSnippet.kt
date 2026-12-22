package app.notekea.core.notes.domain.index

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * [highlight] is the sentence sharing the most words with the search, and [keywords] the few longest shared words, so a
 * row marks those and not whole lines.
 */
data class PassageSnippet(
    val text: String,
    val highlight: IntRange,
    val keywords: List<IntRange> = emptyList()
) {
    companion object {
        /**
         * [passage] without headings, each line made [plain], with its best-scoring sentence (by default, how many
         * [normalized] [words] it holds) as highlight; the first when none scores.
         */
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

        /** The lowercase words of [text] a snippet is looked for by: letters alone, three or more. */
        fun wordsOf(text: String): Set<String> = WORD
            .findAll(text.lowercase())
            .map { it.value }
            .toSet()

        /** A `# comment` in a code block is no heading. */
        private fun withoutHeadings(lines: List<String>): List<String> {
            val fences = FenceTracker()
            return lines.filterNot { isHeading(it, fences) }
        }

        // Every line goes through the fences, in order, so they know where code starts and ends.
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

        private fun sharedWords(
            sentence: String,
            words: Set<String>
        ): Int = WORD.findAll(input = sentence).count {
            it.value in words
        }

        private const val MAX_KEYWORDS = 3

        /** A sentence ends at its marks followed by a space or the end, so "3.500" and "v2.1" stay whole. */
        internal val SENTENCE = Regex(".+?(?:[.!?]+(?=\\s|$)|$)")
        private val WORD = Regex("\\p{L}{3,}")
    }
}
