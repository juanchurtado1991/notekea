package app.notekea.feature.clips.data

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.WebAddress
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

internal object HtmlInline {
    fun of(node: Node): String = tidy(written(node))

    fun tidy(text: String): String = text
        .replace(StringPatterns.WHITESPACE, replacement = " ")
        .replace(SPACE_BEFORE_MARK, "$1")
        .trim()

    fun written(node: Node): String {
        if (node is TextNode) return node.text()
        val element = node as? Element ?: return ""
        if (HtmlMarkdown.isLeftOut(element)) return ""

        val inner = element.childNodes().joinToString("") { written(it) }

        val text = inner.trim()
        val tag = element.normalName()

        return when {
            tag == "br" -> {
                " "
            }

            text.isEmpty() -> {
                inner
            }

            tag == "sup" -> {
                if (isFootnote(element, text)) "" else raised(text) ?: inner
            }

            tag == "strong" || tag == "b" -> {
                spaced(inner, "**$text**")
            }

            tag == "em" || tag == "i" -> {
                spaced(inner, "*$text*")
            }

            tag == "code" ||
                tag == "kbd" ||
                tag == "samp" -> {
                spaced(inner, "`${element.text().trim()}`")
            }

            tag == "a" -> {
                spaced(inner, linkOf(element, text))
            }

            else -> {
                inner
            }
        }
    }

    private fun isFootnote(raised: Element, text: String): Boolean =
        FOOTNOTE.matches(text) || raised.select("a").any { WebAddress.isFragmentOnly(it.attr("href")) }

    // An exponent stays superscript ("10⁶"): written plain, "106" would be another number.
    private fun raised(text: String): String? {
        val marks = text.mapNotNull { SUPERSCRIPTS[it] }
        return marks.takeIf { it.size == text.length }?.joinToString("")
    }

    private fun linkOf(link: Element, text: String): String {
        val address = link.absUrl("href")

        val isInPage = WebAddress.isFragmentOnly(link.attr("href"))
        val isPage = address.startsWith("http") && !isInPage

        val isPlain =
            !isPage ||
                MarkdownPatterns.opensCode(text) ||
                '[' in text ||
                ']' in text

        if (isPlain) return text

        return "[$text](${WebAddress.asLinkTarget(address)})"
    }

    private fun spaced(inner: String, marked: String): String {
        val before = if (inner.firstOrNull()?.isWhitespace() == true) " " else ""
        val after = if (inner.lastOrNull()?.isWhitespace() == true) " " else ""
        return before + marked + after
    }

    // A space is removed before a mark that ends a word ("the end ."), not in "Install .NET".
    private val SPACE_BEFORE_MARK = Regex(" ([.,;:!?)]+)(?=\\s|$)")
    private val FOOTNOTE = Regex("\\[[\\w ]{1,12}]")
    private val SUPERSCRIPTS = "0123456789+-−n".zip("⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻⁻ⁿ").toMap()
}
