package app.notekea.feature.suggestions.domain.facts

import app.notekea.core.common.lineAt
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.feature.suggestions.domain.VaultLook

class FactLines(private val linkFinder: LinkFinder) {
    fun of(look: VaultLook): List<FactLine> {
        return look.written.flatMap { note ->
            val path = note.file.path
            val body = look.texts[path]?.body ?: return@flatMap emptyList()

            linkFinder
                .find(markdown = body)
                .filter { it.kind == LinkKind.WIKI }
                .mapNotNull { link ->
                    val target = look.resolver.closest(link, path)?.takeIf { it != path }
                    val other = target?.let { look.texts[it]?.body } ?: return@mapNotNull null
                    val (start, written) = body.lineAt(link.targetStart)
                    val line = written.trim()
                    val words = wordsOf(line)

                    val hasNumber = DIGIT.containsMatchIn(line.replace(MarkdownPatterns.WIKI_LINK, ""))

                    if (!hasNumber) return@mapNotNull null
                    val excerpt = excerptOf(other, words)
                    if (excerpt.isEmpty()) return@mapNotNull null

                    FactLine(
                        path,
                        target,
                        line,
                        start until start + written.length,
                        excerpt
                    )
                }.distinctBy {
                    it.target to it.line
                }
        }
    }

    private fun excerptOf(text: String, words: Set<String>): String = text
        .lines()
        .filter { DIGIT.containsMatchIn(it) }
        .filter {
            (wordsOf(line = it) intersect words).size >= LEAST_SHARED
        }.take(n = MOST_LINES)
        .joinToString("\n") { it.trim() }

    private fun wordsOf(line: String): Set<String> = TextFolder
        .words(line.replace(MarkdownPatterns.WIKI_LINK, " "), LEAST_LETTERS, false)
        .toSet()

    private companion object {
        const val LEAST_SHARED = 2
        const val LEAST_LETTERS = 4
        const val MOST_LINES = 8
        val DIGIT = Regex("\\d")
    }
}
