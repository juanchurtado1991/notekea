package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownCode
import app.notekea.core.common.markdown.MarkdownPatterns

internal object SiteLinks {
    fun of(text: String, pages: List<ReadPage>): String {
        val sites = pages
            .distinctBy { it.address }
            .groupBy { it.host }
            .mapValues { (_, read) -> read.singleOrNull() }

        val fences = FenceTracker()

        return text.lines().joinToString("\n") { line ->
            if (fences.read(line)) line else linkedIn(line, sites)
        }
    }

    private fun linkedIn(line: String, sites: Map<String, ReadPage?>): String {
        val code = MarkdownCode.inlineRangesOf(line)

        val noted = MarkdownPatterns.WIKI_LINK.replace(line) { link ->
            val target = link.groupValues[MarkdownPatterns.TARGET_GROUP]

            val isSite =
                link.groups[MarkdownPatterns.LABEL_GROUP] == null &&
                    link.groupValues[MarkdownPatterns.EMBED_GROUP].isEmpty() &&
                    !MarkdownCode.isWithin(link.range, code) &&
                    SITE.matches(target)

            pageOf(target, sites)?.takeIf { isSite }?.let(::linkOf) ?: link.value
        }

        if (noted != line) return noted

        val marks = LineMarks.of(line)
        val alone = marks.text.trimEnd()

        val isItemOrText =
            marks.blockStart == marks.indent.length &&
                !marks.isHeading &&
                !marks.isTask

        val page = pageOf(alone, sites)?.takeIf {
            isItemOrText && !marks.isTableRow
        }

        if (page == null || !SITE.matches(alone)) return line
        return line.substring(startIndex = 0, endIndex = marks.textStart) + linkOf(page)
    }

    private fun pageOf(site: String, sites: Map<String, ReadPage?>): ReadPage? =
        sites[site.lowercase().removePrefix("www.")]

    private fun linkOf(page: ReadPage): String = "[${page.host}](${page.address})"

    private val SITE = Regex("[\\w.-]+\\.\\w{2,}")
}
