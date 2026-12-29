package app.notekea.clips.domain

import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.WebAddress

/**
 * A page as its section's index lists it, `- [[docs/Rows|Rows]] ([page](https://…))`: its note's [name] in [folder], and
 * the [address] it was clipped from, which tells it from another of the same title; null in an index that does not say.
 */
internal data class ListedPage(val folder: String, val name: String, val address: String?) {
    val line: String
        get() {
            val link = MarkdownSyntax.WIKI_LINK_OPEN + "$folder/$name|$name" + MarkdownSyntax.WIKI_LINK_CLOSE
            val page = address?.let { "$OPEN[$PAGE](${WebAddress.asLinkTarget(it)}))" }.orEmpty()
            return MarkdownSyntax.BULLET + link + page
        }

    /** Whether this is the page at [url]. */
    fun isAt(url: String): Boolean =
        address != null && PageAddress.keyOf(address) == PageAddress.keyOf(WebAddress.asLinkTarget(url))

    companion object {
        private const val OPEN = " ("
        private const val PAGE = "page"

        /** Null when [line] is no item that opens with a note's link. */
        fun of(line: String): ListedPage? {
            val item = LineMarks.of(line).bulletText ?: return null
            val link = MarkdownPatterns.WIKI_LINK.matchAt(item, 0) ?: return null
            val target = link.groupValues[MarkdownPatterns.TARGET_GROUP].trim()
            val rest = item.substring(link.range.last + 1)

            return ListedPage(
                target.substringBeforeLast('/', ""),
                target.substringAfterLast('/'),
                addressIn(rest)
            )
        }

        private fun addressIn(rest: String): String? {
            if (!rest.startsWith(OPEN)) return null
            val (text, address) = MarkdownPatterns.WEB_LINK.matchAt(rest, OPEN.length)?.destructured ?: return null
            return address.takeIf { text == PAGE }
        }
    }
}
