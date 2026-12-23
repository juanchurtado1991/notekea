package app.notekea.editor.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.StringPatterns.NEW_LINE
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.markdown.MarkdownBlocks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.WebAddress

/** Reads the code, query, link or video title written in a note as its [PieceContent], and writes it back. */
object PieceText {
    private const val QUERY_LANGUAGE = "query"
    private const val SCHEME_END = "://"
    private val BRACKETS = Regex("[\\[\\]|]")

    /** What [written] holds; null when it is none of them. */
    fun read(written: String): PieceContent? {
        val isCode = written.firstOrNull()?.let(MarkdownBlocks::isFenceChar) == true
        if (isCode) return codeOf(written)

        val alone = MarkdownPatterns.unbracketed(written)

        if (WebAddress.BARE.matches(alone)) {
            return PieceContent.Link(alone, alone, false)
        }

        val markdown = MarkdownPatterns.MARKDOWN_LINK.matchEntire(written)
        val isEmbed = markdown?.groupValues?.get(index = 1) == MarkdownPatterns.EMBED_MARK

        if (markdown != null &&
            isEmbed &&
            markdown.groupValues[3].isNotEmpty()
        ) {
            return PieceContent.Title(
                markdown.groupValues[2],
                markdown.groupValues[3]
            )
        }

        MarkdownPatterns.WIKI_LINK
            .matchEntire(written)
            ?.takeIf { it.groupValues[1].isEmpty() }
            ?.let { match ->
                // In a table the `|` before the label is escaped, so the target ends with the `\`.
                val target = match.groupValues[2].removeSuffix("\\").trim()

                return PieceContent.Link(
                    match.groupValues[3].ifEmpty { target },
                    target,
                    true
                )
            }

        return markdown?.takeIf { !isEmbed }?.let { match ->
            PieceContent.Link(
                match.groupValues[2],
                match.groupValues[3],
                false
            )
        }
    }

    /** [content] as a note writes it; [isInTable] escapes a link's `|` for a table row. */
    fun write(content: PieceContent, isInTable: Boolean = false): String = when (content) {
        is PieceContent.Code -> {
            fenced(
                content.language.trim(),
                content.text
            )
        }

        is PieceContent.Query -> {
            fenced(QUERY_LANGUAGE, content.text)
        }

        is PieceContent.Title -> {
            MarkdownPatterns.EMBED_MARK + labelled(content.title, content.address)
        }

        is PieceContent.Link -> {
            val isNoteLink = content.isNote && SCHEME_END !in content.address

            if (isNoteLink) {
                noteLink(content, isInTable)
            } else {
                webLink(content.text, content.address)
            }
        }
    }

    /** The embed [written] asking for a [width] in dp, or for the image's own when null. */
    fun withWidth(written: String, width: Int?): String {
        MarkdownPatterns.WIKI_EMBED.matchEntire(written)?.let { match ->
            val target = match.groups[2]!!.range
            val inside = target.first..(match.groups[3]?.range ?: target).last
            return written.replaceRange(inside, resized(written.substring(inside), width))
        }

        val match = MarkdownPatterns.MARKDOWN_EMBED
            .matchEntire(written)
            ?.takeIf { it.groupValues[3].isNotEmpty() }
            ?: return written

        return "${MarkdownPatterns.EMBED_MARK}[${resized(match.groupValues[2], width)}](${match.groupValues[3]})"
    }

    // [text] ending in [width] instead of the size it had; a table's cell keeps its pipes escaped.
    private fun resized(text: String, width: Int?): String {
        val option = EmbedText.widthOption(width)
        val isEscaped = MarkdownSyntax.LINK_LABEL_SEPARATOR_ESCAPED in text

        return text.replace(MarkdownPatterns.EMBED_SIZE_AT_END, "") +
            if (isEscaped) MarkdownSyntax.inCell(option) else option
    }

    private fun codeOf(written: String): PieceContent {
        val lines = written.split(NEW_LINE_CHAR)
        val language = lines.first().trimStart(MarkdownBlocks::isFenceChar).trim()

        val text = lines
            .subList(
                fromIndex = 1,
                toIndex = maxOf(1, lines.size - 1)
            ).joinToString(NEW_LINE)

        return if (language == QUERY_LANGUAGE) {
            PieceContent.Query(text)
        } else {
            PieceContent.Code(language, text)
        }
    }

    /** A fence longer than any fence line of the text, which would close it early. */
    private fun fenced(language: String, text: String): String {
        val fence = MarkdownBlocks.backtickFenceFor(text)
        return fence + language + NEW_LINE + text.trimEnd() + NEW_LINE + fence
    }

    private fun noteLink(link: PieceContent.Link, isInTable: Boolean): String {
        val target = link.address.replace(BRACKETS, "").trim()
        val label = link.text.replace(BRACKETS, "").trim()
        val isPlain = label.isEmpty() || label == target

        val separator = if (isInTable) {
            MarkdownSyntax.LINK_LABEL_SEPARATOR_ESCAPED
        } else {
            MarkdownSyntax.LINK_LABEL_SEPARATOR
        }

        return MarkdownSyntax.WIKI_LINK_OPEN + target + (if (isPlain) "" else separator + label) +
            MarkdownSyntax.WIKI_LINK_CLOSE
    }

    /** `[text](address)` without what would end either part early; `<address>` when that is all it shows. */
    private fun webLink(text: String, address: String): String {
        val trimmed = address.trim()
        val isOwnText = text.isNotBlank() && text.trim() != trimmed
        val isAlone = !isOwnText && WebAddress.BARE.matches(trimmed)
        if (isAlone) return "<$trimmed>"

        return labelled(
            text.ifBlank { address },
            address
        )
    }

    private fun labelled(text: String, address: String): String {
        val shown = text.replace(BRACKETS, StringPatterns.SPACE).trim()

        // `[text](address "title")`: the title's spaces are its own.
        val title = MarkdownPatterns.LINK_TITLE
            .find(address.trim())
            ?.value
            .orEmpty()

        val target = WebAddress.asLinkTarget(address.trim().removeSuffix(title))

        return "[$shown]($target$title)"
    }
}
