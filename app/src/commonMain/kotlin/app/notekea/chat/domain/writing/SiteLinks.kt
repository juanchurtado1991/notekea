package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns

/**
 * A site a note from the web names as its source links the page of it that was read: the model writes sites bare, or
 * as notes (`[[garvillo.com]]`) whose brackets go as no such note exists. Of two pages of one site nothing says which,
 * so it stays as written.
 */
internal object SiteLinks {
    /** [text] with each site of [pages] written as a note, or alone on its line, made the link to its page. */
    fun of(text: String, pages: List<ReadPage>): String {
        val sites = pages
            .distinctBy { it.address }
            .groupBy { it.host }
            .mapValues { (_, read) -> read.singleOrNull() }

        return text.lines().joinToString(separator = "\n") { line ->
            linkedIn(line = line, sites = sites)
        }
    }

    // [line] with a site written as a note ("[[site.org]]") made a link, or a site alone on it, in a list or not.
    private fun linkedIn(line: String, sites: Map<String, ReadPage?>): String {
        val noted = MarkdownPatterns.WIKI_LINK.replace(input = line) { link ->
            val target = link.groupValues[MarkdownPatterns.TARGET_GROUP]

            val isSite =
                link.groups[MarkdownPatterns.LABEL_GROUP] == null &&
                    link.groupValues[MarkdownPatterns.EMBED_GROUP].isEmpty() &&
                    SITE.matches(input = target)

            pageOf(site = target, sites = sites)?.takeIf { isSite }?.let(::linkOf) ?: link.value
        }

        if (noted != line) return noted

        val marks = LineMarks.of(line = line)
        val alone = marks.text.trimEnd()

        val isItemOrText =
            marks.blockStart == marks.indent.length &&
                !marks.isHeading &&
                !marks.isTask

        val page = pageOf(site = alone, sites = sites)?.takeIf {
            isItemOrText && !marks.isTableRow
        }

        if (page == null || !SITE.matches(input = alone)) return line
        return line.substring(startIndex = 0, endIndex = marks.textStart) + linkOf(page = page)
    }

    private fun pageOf(site: String, sites: Map<String, ReadPage?>): ReadPage? =
        sites[site.lowercase().removePrefix(prefix = "www.")]

    private fun linkOf(page: ReadPage): String = "[${page.host}](${page.address})"

    // A site's name: "garvillo.com", "www.cp.pt".
    private val SITE = Regex(pattern = "[\\w.-]+\\.\\w{2,}")
}
