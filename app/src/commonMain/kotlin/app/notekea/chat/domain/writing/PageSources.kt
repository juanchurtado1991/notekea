package app.notekea.chat.domain.writing

import app.notekea.chat.domain.language.NoteHeadings
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownCode
import app.notekea.core.domain.markdown.WebAddress

/**
 * A note written from web pages lists, by code, the pages it does not link.
 */
internal object PageSources {
    /**
     * [text] with every page of [pages] it does not link listed under it, in [language] (its English name): under the
     * sources heading the text ends with, if it has one, else under a new one.
     */
    fun listed(text: String, pages: List<ReadPage>, language: String?): String {
        val linked = ADDRESS
            .findAll(input = text)
            .map { it.value }
            .toSet()

        val unlinked = pages
            .distinctBy { it.address }
            .filterNot {
                it.address in linked
            }

        if (unlinked.isEmpty()) return text

        val lines = unlinked.joinToString("\n") { page ->
            "- [${nameOf(page)}](${page.address})"
        }

        val body = text.trimEnd()
        if (isSourcesLast(body)) return "$body\n$lines"

        return "$body\n\n## ${NoteHeadings.sources(language)}\n$lines"
    }

    // Whether the text ends with a list of its sources, whatever its heading says in whatever language: under its last
    // heading, a list each of whose items links a page or names a site ("- Rome2rio.com").
    private fun isSourcesLast(text: String): Boolean {
        val all = MarkdownCode.linesOutsideFences(text)
        val heading = all.indexOfLast { LineMarks.of(it).isSectionHeading }
        if (heading < 0) return false

        val lines = all
            .drop(n = heading + 1)
            .filter { it.isNotBlank() }

        return lines.isNotEmpty() && lines.all { line ->
            val item = LineMarks
                .of(line = line)
                .takeIf { it.isListItem }
                ?.text
                ?.trim()
                ?.ifEmpty { null }

            val isSite = item != null && SITE.containsMatchIn(item)
            item != null && (ADDRESS.containsMatchIn(item) || isSite)
        }
    }

    // The page's title when it has one, else its site; brackets dropped, as they would end the link's text.
    private fun nameOf(page: ReadPage): String {
        val title = page
            .title
            .trim()
            .let {
                LineMarks.of(line = it).run {
                    if (isHeading) headingTitle else it
                }
            }.replace(regex = BRACKETS, replacement = "")
            .take(MOST_TITLE)

        return title.ifBlank { page.host }
    }

    // A web address, without the brackets, quotes or marks around it (`code`, **bold**, a table's |) or the stop.
    private val ADDRESS = Regex("https?://[^\\s<>()\\[\\]`|]*[^\\s<>()\\[\\]`|*~_.,;:!?'\"]")

    // A site's name as an address writes it: "rome2rio.com", "www.cp.pt".
    private val SITE = Regex(
        "(?<![\\p{L}\\p{N}@])[\\p{L}\\p{N}-]+${WebAddress.INNER_HOST_PARTS}\\.\\p{L}{2,}\\b"
    )

    private const val MOST_TITLE = 100
    private val BRACKETS = Regex("[\\[\\]]")
}
