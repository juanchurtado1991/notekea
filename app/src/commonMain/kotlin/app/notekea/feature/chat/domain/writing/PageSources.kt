package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownCode
import app.notekea.core.common.markdown.WebAddress
import app.notekea.feature.chat.domain.language.NoteHeadings

internal object PageSources {
    fun listed(text: String, pages: List<ReadPage>, request: String): String {
        val linked = WebLinks.addressesIn(text).toSet()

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

        return "$body\n\n## ${NoteHeadings.sources(request)}\n$lines"
    }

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
            item != null && (WebLinks.addressesIn(item).isNotEmpty() || isSite)
        }
    }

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

    val SITE = Regex("(?<![\\p{L}\\p{N}@])[\\p{L}\\p{N}-]+${WebAddress.INNER_HOST_PARTS}\\.\\p{L}{2,}\\b")

    private const val MOST_TITLE = 100
    private val BRACKETS = Regex("[\\[\\]]")
}
