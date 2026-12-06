package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver

/**
 * The lines a note writes about another it links that hold a number (an amount, a date, a count): the facts two
 * notes may tell differently, for the model to compare ([FactCheck]). Only a linked note that has numbers too.
 */
class FactLines(private val linkFinder: LinkFinder) {
    fun of(look: VaultLook): List<FactLine> {
        val resolver = LinkResolver(
            notePaths = look.notes.map { it.file.path },
            attachmentPaths = look.attachments
        )

        return look.written.flatMap { note ->
            val path = note.file.path
            val body = look.texts[path]?.body ?: return@flatMap emptyList()

            linkFinder
                .find(markdown = body)
                .filter { it.kind == LinkKind.WIKI }
                .mapNotNull { link ->
                    val target = resolver.closest(link = link, source = path)?.takeIf {
                        it != path
                    } ?: return@mapNotNull null

                    val hasNumbers = look
                        .texts[target]
                        ?.body
                        ?.let { DIGIT.containsMatchIn(input = it) } == true

                    val line = lineAround(body = body, index = link.targetStart)

                    FactLine(source = path, target = target, line = line.second, place = line.first)
                        .takeIf {
                            hasNumbers && DIGIT.containsMatchIn(input = it.line.replace(regex = LINK, replacement = ""))
                        }
                }
                .distinctBy {
                    it.target to it.line
                }
        }
    }

    private fun lineAround(body: String, index: Int): Pair<IntRange, String> {
        val start = body.lastIndexOf(char = '\n', startIndex = index) + 1
        val end = body.indexOf(char = '\n', startIndex = index).takeIf { it >= 0 } ?: body.length
        return (start until end) to body.substring(startIndex = start, endIndex = end).trim()
    }

    private companion object {
        val DIGIT = Regex(pattern = "\\d")
        val LINK = Regex(pattern = "\\[\\[[^\\]]*]]")
    }
}
