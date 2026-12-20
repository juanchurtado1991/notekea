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
    private const val BACKTICK = '`'
    private const val QUERY_LANGUAGE = "query"
    private const val SCHEME_END = "://"
    private val BRACKETS = Regex(pattern = "[\\[\\]|]")
    private val LINK_TITLE = Regex(pattern = "\\s+(?:\"[^\"]*\"|'[^']*')$")
    private val WIDTH = Regex(pattern = "\\|\\s*\\d{1,5}(?:x\\d{1,5})?\\s*$")

    /** What [written] holds; null when it is none of them. */
    fun read(written: String): PieceContent? {
        val isCode = written.firstOrNull()?.let(MarkdownBlocks::isFenceChar) == true
        if (isCode) return codeOf(written = written)

        val alone = MarkdownPatterns.unbracketed(written = written)

        if (WebAddress.BARE.matches(input = alone)) {
            return PieceContent.Link(text = alone, address = alone, isNote = false)
        }

        val markdown = MarkdownPatterns.MARKDOWN_LINK.matchEntire(input = written)
        val isEmbed = markdown?.groupValues?.get(index = 1) == MarkdownPatterns.EMBED_MARK

        if (markdown != null &&
            isEmbed &&
            markdown.groupValues[3].isNotEmpty()
        ) {
            return PieceContent.Title(
                title = markdown.groupValues[2],
                address = markdown.groupValues[3]
            )
        }

        MarkdownPatterns.WIKI_LINK
            .matchEntire(input = written)
            ?.takeIf { it.groupValues[1].isEmpty() }
            ?.let { match ->
                // In a table the `|` before the label is escaped, so the target ends with the `\`.
                val target = match.groupValues[2].removeSuffix(suffix = "\\").trim()

                return PieceContent.Link(
                    text = match.groupValues[3].ifEmpty { target },
                    address = target,
                    isNote = true
                )
            }

        return markdown?.takeIf { !isEmbed }?.let { match ->
            PieceContent.Link(
                text = match.groupValues[2],
                address = match.groupValues[3],
                isNote = false
            )
        }
    }

    /** [content] as a note writes it; [isInTable] for a link in a table's row, where its `|` is escaped. */
    fun write(content: PieceContent, isInTable: Boolean = false): String = when (content) {
        is PieceContent.Code -> {
            fenced(
                language = content.language.trim(),
                text = content.text
            )
        }

        is PieceContent.Query -> {
            fenced(language = QUERY_LANGUAGE, text = content.text)
        }

        is PieceContent.Title -> {
            MarkdownPatterns.EMBED_MARK + labelled(text = content.title, address = content.address)
        }

        is PieceContent.Link -> {
            val isNoteLink = content.isNote && SCHEME_END !in content.address

            if (isNoteLink) {
                noteLink(link = content, isInTable = isInTable)
            } else {
                webLink(text = content.text, address = content.address)
            }
        }
    }

    /** The embed [written] asking for a [width] in dp, or for the image's own when null. */
    fun withWidth(written: String, width: Int?): String {
        val option = width?.let {
            MarkdownSyntax.LINK_LABEL_SEPARATOR + it
        }.orEmpty()

        MarkdownPatterns.WIKI_EMBED.matchEntire(input = written)?.let { match ->
            return MarkdownPatterns.WIKI_EMBED_OPEN + match.groupValues[2] + option +
                MarkdownSyntax.WIKI_LINK_CLOSE
        }

        val match = MarkdownPatterns.MARKDOWN_EMBED.matchEntire(input = written)
            ?.takeIf { it.groupValues[3].isNotEmpty() }
            ?: return written

        val alt = match.groupValues[2].replace(regex = WIDTH, replacement = "")

        return "${MarkdownPatterns.EMBED_MARK}[$alt$option](${match.groupValues[3]})"
    }

    private fun codeOf(written: String): PieceContent {
        val lines = written.split(NEW_LINE_CHAR)
        val language = lines.first().trimStart(MarkdownBlocks::isFenceChar).trim()

        val text = lines
            .subList(
                fromIndex = 1,
                toIndex = maxOf(1, lines.size - 1)
            )
            .joinToString(separator = NEW_LINE)

        return if (language == QUERY_LANGUAGE) {
            PieceContent.Query(text = text)
        } else {
            PieceContent.Code(language = language, text = text)
        }
    }

    /** A fence longer than any fence line of the text, which would close it early. */
    private fun fenced(language: String, text: String): String {
        val longest = text
            .split(NEW_LINE_CHAR)
            .mapNotNull {
                MarkdownSyntax.FENCE_LINE
                    .find(input = it)
                    ?.groupValues
                    ?.get(index = 1)
            }
            .filter {
                it.first() == BACKTICK
            }
            .maxOfOrNull { it.length } ?: 0

        val fence = BACKTICK.toString().repeat(n = maxOf(MarkdownSyntax.FENCE.length, longest + 1))
        return fence + language + NEW_LINE + text.trimEnd() + NEW_LINE + fence
    }

    private fun noteLink(link: PieceContent.Link, isInTable: Boolean): String {
        val target = link.address.replace(regex = BRACKETS, replacement = "").trim()
        val label = link.text.replace(regex = BRACKETS, replacement = "").trim()
        val isPlain = label.isEmpty() || label == target

        val separator = if (isInTable) {
            MarkdownSyntax.LINK_LABEL_SEPARATOR_ESCAPED
        } else {
            MarkdownSyntax.LINK_LABEL_SEPARATOR
        }

        return MarkdownSyntax.WIKI_LINK_OPEN + target + (if (isPlain) "" else separator + label) +
            MarkdownSyntax.WIKI_LINK_CLOSE
    }

    /** `[text](address)`, without what would end either part early; `<address>` when that is all it shows. */
    private fun webLink(text: String, address: String): String {
        val trimmed = address.trim()
        val isOwnText = text.isNotBlank() && text.trim() != trimmed
        val isAlone = !isOwnText && WebAddress.BARE.matches(input = trimmed)
        if (isAlone) return "<$trimmed>"

        return labelled(
            text = text.ifBlank { address },
            address = address
        )
    }

    private fun labelled(text: String, address: String): String {
        val shown = text.replace(regex = BRACKETS, replacement = StringPatterns.SPACE).trim()

        // `[text](address "title")`: the title's spaces are its own.
        val title = LINK_TITLE.find(input = address.trim())?.value.orEmpty()

        val target = address
            .trim()
            .removeSuffix(suffix = title)
            .replace(oldValue = StringPatterns.SPACE, newValue = "%20")
            .replace(oldValue = "(", newValue = "%28")
            .replace(oldValue = ")", newValue = "%29")

        return "[$shown]($target$title)"
    }
}
