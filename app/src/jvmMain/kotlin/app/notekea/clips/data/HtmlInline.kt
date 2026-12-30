package app.notekea.clips.data

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.WebAddress
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/** The text of a paragraph, an item or a cell as Markdown: its bold, italic, code and links, on one line. */
internal object HtmlInline {
    fun of(node: Node): String = tidy(written(node))

    /** [text] on one line, its runs of spaces one space, none before a mark that ends a word. */
    fun tidy(text: String): String = text
        .replace(StringPatterns.WHITESPACE, replacement = " ")
        .replace(SPACE_BEFORE_MARK, "$1")
        .trim()

    /** [node]'s text with the spaces at its ends, which part it from what is beside it in its line. */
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
                spaced(
                    inner,
                    linkOf(element, text)
                )
            }

            else -> {
                inner
            }
        }
    }

    // A footnote's number, "[12]" or a link into the page: it points into a page the note does not have.
    private fun isFootnote(raised: Element, text: String): Boolean =
        FOOTNOTE.matches(text) || raised.select("a").any { WebAddress.isFragmentOnly(it.attr("href")) }

    // An exponent keeps its place, as "10⁶": written plain, "106" would be another number. Null for other text ("4th").
    private fun raised(text: String): String? {
        val marks = text.mapNotNull { SUPERSCRIPTS[it] }
        return marks.takeIf { it.size == text.length }?.joinToString("")
    }

    // A link to another page keeps its address, whole; one into this page, or of no address, only its words.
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

    // The spaces the element had around its words stay outside its marks: "a <b>b </b>c" is "a **b** c".
    private fun spaced(inner: String, marked: String): String {
        val before = if (inner.firstOrNull()?.isWhitespace() == true) " " else ""
        val after = if (inner.lastOrNull()?.isWhitespace() == true) " " else ""
        return before + marked + after
    }

    // "the end ." and not "Install .NET": a mark with a word after it starts that word.
    private val SPACE_BEFORE_MARK = Regex(" ([.,;:!?)]+)(?=\\s|$)")
    private val FOOTNOTE = Regex("\\[[\\w ]{1,12}]")
    private val SUPERSCRIPTS = "0123456789+-−n".zip("⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻⁻ⁿ").toMap()
}
