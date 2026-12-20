package app.notekea.chat.domain.writing

import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.core.domain.markdown.LineMarks

/**
 * A note written from web pages lists, by the code, the pages it was written from that its text does not link: the
 * model names them as plain sites ("Rome2rio.com") or leaves one out.
 */
internal object PageSources {
    /**
     * [text] with every page of [pages] it does not link listed under it, in the language of [request]: under the
     * sources heading the text ends with, if it has one, else under a new one.
     */
    fun listed(text: String, pages: List<ReadPage>, request: String): String {
        val linked = PageLinks.ADDRESS
            .findAll(input = text)
            .map { it.value }
            .toSet()

        val unlinked = pages
            .distinctBy { it.address }
            .filterNot {
                it.address in linked
            }

        if (unlinked.isEmpty()) return text

        val lines = unlinked.joinToString(separator = "\n") { page ->
            "- [${nameOf(page = page)}](${page.address})"
        }

        val body = text.trimEnd()
        if (isSourcesLast(text = body)) return "$body\n$lines"

        val heading = HEADINGS[SpokenLanguage.of(text = request)] ?: HEADING
        return "$body\n\n## $heading\n$lines"
    }

    // Whether the text ends with a list of its sources, whatever its heading says in whatever language: under its last
    // heading, a list each of whose items links a page or names a site ("- Rome2rio.com").
    private fun isSourcesLast(text: String): Boolean {
        val all = text.lines()
        val heading = all.indexOfLast { LineMarks.of(line = it).isSectionHeading }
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

            val isSite = item != null && SITE.containsMatchIn(input = item)
            item != null && (PageLinks.ADDRESS.containsMatchIn(input = item) || isSite)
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
            }
            .replace(regex = BRACKETS, replacement = "")
            .take(n = MOST_TITLE)

        return title.ifBlank {
            page
                .address
                .substringAfter(delimiter = "://")
                .substringBefore(delimiter = '/')
        }
    }

    private const val HEADING = "Sources"

    private val HEADINGS = mapOf(
        "Spanish" to "Fuentes",
        "French" to "Sources",
        "Portuguese" to "Fontes"
    )

    // A site's name as an address writes it: "rome2rio.com", "www.cp.pt".
    private val SITE = Regex(
        pattern = "(?<![\\p{L}\\p{N}@])[\\p{L}\\p{N}-]+(?:\\.[\\p{L}\\p{N}-]+)*\\.\\p{L}{2,}\\b"
    )

    private const val MOST_TITLE = 100
    private val BRACKETS = Regex(pattern = "[\\[\\]]")
}
