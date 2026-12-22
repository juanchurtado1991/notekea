package app.notekea.suggestions.domain

import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver

/**
 * The lines a note writes about another it links that hold a number (an amount, a date, a count), each with the
 * linked note's lines on the same thing: those that share [LEAST_SHARED] of its words and hold a number too. Only a
 * line the other note speaks of is a fact two notes may tell differently, for the model to compare ([FactCheck]).
 */
class FactLines(private val linkFinder: LinkFinder) {
    fun of(look: VaultLook): List<FactLine> {
        val resolver = LinkResolver(
            look.notes.map { it.file.path },
            look.attachments
        )

        return look.written.flatMap { note ->
            val path = note.file.path
            val body = look.texts[path]?.body ?: return@flatMap emptyList()

            linkFinder
                .find(markdown = body)
                .filter { it.kind == LinkKind.WIKI }
                .mapNotNull { link ->
                    val target = resolver.closest(link, path)?.takeIf { it != path }
                    val other = target?.let { look.texts[it]?.body } ?: return@mapNotNull null
                    val (place, line) = lineAround(body, link.targetStart)
                    val words = wordsOf(line)

                    val hasNumber = DIGIT.containsMatchIn(
                        line.replace(MarkdownPatterns.WIKI_LINK, "")
                    )

                    if (!hasNumber) return@mapNotNull null
                    val excerpt = excerptOf(other, words)
                    if (excerpt.isEmpty()) return@mapNotNull null

                    FactLine(
                        path,
                        target,
                        line,
                        place,
                        excerpt
                    )
                }.distinctBy {
                    it.target to it.line
                }
        }
    }

    // The other note's lines that share words with the line and hold a number: what it says of the same thing.
    private fun excerptOf(text: String, words: Set<String>): String = text
        .lines()
        .filter { DIGIT.containsMatchIn(it) }
        .filter {
            (wordsOf(line = it) intersect words).size >= LEAST_SHARED
        }.take(n = MOST_LINES)
        .joinToString("\n") { it.trim() }

    private fun wordsOf(line: String): Set<String> = WORD
        .findAll(
            input = line.replace(MarkdownPatterns.WIKI_LINK, " ").lowercase()
        ).map { it.value }
        .filter { it.length >= LEAST_LETTERS }
        .toSet()

    private fun lineAround(body: String, index: Int): Pair<IntRange, String> {
        val start = body.lastIndexOf(char = '\n', startIndex = index) + 1
        val end = body.indexOf(char = '\n', startIndex = index).takeIf { it >= 0 } ?: body.length
        return (start until end) to body.substring(start, end).trim()
    }

    private companion object {
        const val LEAST_SHARED = 2
        const val LEAST_LETTERS = 4
        const val MOST_LINES = 8
        val DIGIT = Regex("\\d")
        val WORD = Regex("\\p{L}+")
    }
}
