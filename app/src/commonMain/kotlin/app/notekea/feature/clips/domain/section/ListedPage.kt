package app.notekea.feature.clips.domain.section

import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.common.markdown.WebAddress
import app.notekea.feature.clips.domain.article.PageAddress

internal data class ListedPage(val folder: String, val name: String, val address: String?) {
    val line: String
        get() {
            val link = MarkdownSyntax.WIKI_LINK_OPEN + "$folder/$name|$name" + MarkdownSyntax.WIKI_LINK_CLOSE
            val page = address?.let { "$OPEN[$PAGE](${WebAddress.asLinkTarget(it)}))" }.orEmpty()
            return MarkdownSyntax.BULLET + link + page
        }

    fun isAt(url: String): Boolean =
        address != null && PageAddress.keyOf(address) == PageAddress.keyOf(WebAddress.asLinkTarget(url))

    companion object {
        private const val OPEN = " ("
        private const val PAGE = "page"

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
