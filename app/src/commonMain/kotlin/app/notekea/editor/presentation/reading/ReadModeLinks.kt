package app.notekea.editor.presentation.reading

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.StringPatterns.NEW_LINE
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.WebAddress
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.StudyDeck
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.percentDecoded

/**
 * Links in a drawn note. [prepare] rewrites what the renderer does not know as Markdown links: a wiki link to
 * `notekea:<target>`, a tag to `notekea-tag:<tag>`, an embedded note as a plain link and a file embedded in a paragraph
 * or table cell as an image or link. [classify] turns a clicked link back into a note, a tag, a file or an address.
 */
class ReadModeLinks {
    fun prepare(body: String): String {
        val fences = FenceTracker()

        return body
            .split(NEW_LINE_CHAR)
            .joinToString(separator = NEW_LINE) { line ->
                if (fences.read(text = line)) line else linkLine(line = line)
            }
    }

    fun classify(uri: String): ReadLink? = when {
        uri.startsWith(prefix = TAG_SCHEME) -> {
            ReadLink.Tag(
                name = percentDecoded(target = uri.removePrefix(prefix = TAG_SCHEME))
            )
        }

        uri.startsWith(prefix = FILE_SCHEME) -> {
            ReadLink.File(target = fileOf(address = uri).first)
        }

        uri.startsWith(prefix = SCHEME) -> {
            ReadLink.Note(
                target = percentDecoded(target = uri.removePrefix(prefix = SCHEME)),
                kind = LinkKind.WIKI
            )
        }

        uri.startsWith(char = MarkdownSyntax.HEADING_ANCHOR_CHAR) -> {
            null
        }

        OTHER_SCHEME.containsMatchIn(input = uri) -> {
            ReadLink.External(uri = uri)
        }

        else -> {
            ReadLink.Note(
                target = uri.substringBefore(delimiter = MarkdownSyntax.HEADING_ANCHOR_CHAR),
                kind = LinkKind.MARKDOWN_ENCODED
            )
        }
    }

    /** Where one link leads, as a note writes it ([written], with its marks); null for a heading of the same note. */
    fun linkOf(written: String): ReadLink? {
        val alone = written.removeSurrounding(prefix = "<", suffix = ">")
        if (WebAddress.BARE.matches(input = alone)) return ReadLink.External(uri = alone)

        val address = linkLine(line = written)
            .substringAfterLast(
                delimiter = MarkdownSyntax.LINK_TEXT_CLOSE + MarkdownSyntax.LINK_TARGET_OPEN,
                missingDelimiterValue = StringPatterns.EMPTY
            )
            .removeSuffix(suffix = MarkdownSyntax.LINK_TARGET_CLOSE)

        return address.takeIf { it.isNotBlank() }?.let { classify(uri = it) }
    }

    /** Rewrites the tags and wiki links of one line that are not inside inline code. */
    private fun linkLine(line: String): String {
        val withTags = tagLine(line = line)

        val code = INLINE_CODE
            .findAll(input = withTags)
            .map { it.range }
            .toList()

        return WIKI_LINK.replace(input = withTags) { match ->
            val inCode = code.any {
                it.first <= match.range.first && match.range.last <= it.last
            }

            val inner = match.groupValues[1].replace(
                oldValue = ESCAPED_SEPARATOR,
                newValue = MarkdownSyntax.LINK_LABEL_SEPARATOR
            )

            when {
                inCode -> match.value

                match.value.startsWith(
                    prefix = EMBED_MARK
                ) && isFile(inner = inner) -> fileEmbed(inner = inner)

                // Unescaped, or a table's `[[A\|b]]` would lead to a note named `A\`.
                else -> markdownLink(inner = inner) ?: match.value
            }
        }
    }

    /** Rewrites each `#tag` of one line as a link, leaving alone those inside code, links and web addresses. */
    private fun tagLine(line: String): String {
        val protected = listOf(
            INLINE_CODE,
            WIKI_LINK,
            MARKDOWN_LINK,
            AUTOLINK,
            WEB_ADDRESS
        ).flatMap { pattern ->
            pattern.findAll(input = line).map { it.range }
        }

        return MarkdownSyntax.TAG.replace(input = line) { match ->
            val isProtected = protected.any {
                it.first <= match.range.first && match.range.last <= it.last
            }

            val isDeckTag = match.groupValues[1].equals(other = StudyDeck.TAG, ignoreCase = true)

            when {
                isProtected -> {
                    match.value
                }

                // What makes a note a deck is for Notekea, not to read.
                isDeckTag -> {
                    StringPatterns.EMPTY
                }

                else -> {
                    link(
                        text = match.value,
                        address = TAG_SCHEME + encoded(text = match.groupValues[1])
                    )
                }
            }
        }
    }

    /** `Arepas#Dough|the arepas` → `[the arepas](notekea:Arepas)`; null for a link to a heading of this note. */
    private fun markdownLink(inner: String): String? {
        val written = inner.substringBefore(delimiter = MarkdownSyntax.LINK_LABEL_SEPARATOR_CHAR)

        val label = inner.substringAfter(
            delimiter = MarkdownSyntax.LINK_LABEL_SEPARATOR_CHAR,
            missingDelimiterValue = written
        )
            .trim()

        val target = written
            .substringBefore(delimiter = MarkdownSyntax.HEADING_ANCHOR_CHAR)
            .substringBefore(delimiter = MarkdownSyntax.BLOCK_ANCHOR_CHAR)
            .trim()

        if (target.isEmpty()) return null

        val escaped = label.replace(
            oldValue = MarkdownSyntax.LINK_TEXT_CLOSE,
            newValue = ESCAPED_LINK_TEXT_CLOSE
        )

        return link(
            text = escaped,
            address = SCHEME + encoded(text = target)
        )
    }

    /**
     * A file embedded in a paragraph or a table cell: an image becomes a Markdown image (`photo.png|80` →
     * `![photo.png](notekea-file:photo.png?width=80)`), drawn at that width; any other file a link that
     * opens it (`menu.pdf|The menu` → `[The menu](notekea-file:menu.pdf)`).
     */
    private fun fileEmbed(inner: String): String {
        val target = inner.substringBefore(
            delimiter = MarkdownSyntax.LINK_LABEL_SEPARATOR_CHAR
        ).trim()

        val option = inner.substringAfter(
            delimiter = MarkdownSyntax.LINK_LABEL_SEPARATOR_CHAR,
            missingDelimiterValue = target
        ).trim()

        val width = option.takeIf {
            WIDTH.matches(input = it)
        }?.substringBefore(delimiter = WIDTH_HEIGHT_SEPARATOR)

        val label = if (width != null || option == target) target else option
        val address = FILE_SCHEME + encoded(text = target)

        if (AttachmentKind.of(name = target) != AttachmentKind.IMAGE) {
            return link(text = label, address = address)
        }

        return EMBED_MARK + link(
            text = label,
            address = address + (
                width?.let {
                    WIDTH_QUERY + it
                }.orEmpty()
                )
        )
    }

    /** The file and the width a file address of [prepare] names, from `notekea-file:photo.png?width=80`. */
    fun fileOf(address: String): Pair<String, Int?> {
        val written = address.removePrefix(prefix = FILE_SCHEME)
        val target = percentDecoded(target = written.substringBefore(delimiter = WIDTH_QUERY))

        val width = written.substringAfter(
            delimiter = WIDTH_QUERY,
            missingDelimiterValue = StringPatterns.EMPTY
        )

        return target to width.toIntOrNull()
    }

    /** Whether an embed's [inner] text names a file, not a note: its name has an extension other than `.md`. */
    private fun isFile(inner: String): Boolean {
        val name = inner
            .substringBefore(delimiter = MarkdownSyntax.LINK_LABEL_SEPARATOR_CHAR)
            .substringBefore(delimiter = MarkdownSyntax.HEADING_ANCHOR_CHAR)
            .substringAfterLast(delimiter = RelativePath.SEPARATOR)

        return FILE_EXTENSION.containsMatchIn(input = name) &&
            !name.endsWith(suffix = RelativePath.MARKDOWN_EXTENSION, ignoreCase = true)
    }

    /** A Markdown link `[text](address)`. */
    private fun link(
        text: String,
        address: String
    ): String = MarkdownSyntax.LINK_TEXT_OPEN + text + MarkdownSyntax.LINK_TEXT_CLOSE +
        MarkdownSyntax.LINK_TARGET_OPEN +
        address + MarkdownSyntax.LINK_TARGET_CLOSE

    /** Percent-encodes everything but unreserved characters and `/`, so the renderer keeps the address whole. */
    private fun encoded(text: String): String = text
        .encodeToByteArray()
        .joinToString(separator = StringPatterns.EMPTY) { byte ->
            val char = (byte.toInt() and BYTE_MASK).toChar()

            val isUnreserved = byte >= 0 && (char.isLetterOrDigit() || char in UNRESERVED)

            if (isUnreserved) {
                char.toString()
            } else {
                PERCENT + (byte.toInt() and BYTE_MASK)
                    .toString(radix = HEX_RADIX)
                    .uppercase()
                    .padStart(length = HEX_DIGITS, padChar = StringPatterns.ZERO_CHAR)
            }
        }

    companion object {
        /** The address scheme of a link to a note, as rewritten by [prepare]. */
        const val SCHEME = "notekea:"

        /** The address scheme of a link to a file embedded in a paragraph, as rewritten by [prepare]. */
        const val FILE_SCHEME = "notekea-file:"

        /** The address scheme of a link to search a tag, as rewritten by [prepare]. */
        const val TAG_SCHEME = "notekea-tag:"
        private const val BYTE_MASK = 0xFF
        private const val EMBED_MARK = "!"
        private const val ESCAPED_SEPARATOR = "\\|"
        private const val WIDTH_HEIGHT_SEPARATOR = "x"
        private const val WIDTH_QUERY = "?width="
        private val FILE_EXTENSION = Regex(pattern = "\\.[A-Za-z0-9]{1,8}$")
        private val WIDTH = Regex(pattern = "\\d{1,5}(?:x\\d{1,5})?")
        private const val ESCAPED_LINK_TEXT_CLOSE = "\\]"
        private const val HEX_DIGITS = 2
        private const val PERCENT = "%"
        private const val HEX_RADIX = 16
        private const val UNRESERVED = "-._~/"
        private val INLINE_CODE = Regex(pattern = "(`+).+?\\1")
        private val OTHER_SCHEME = Regex(pattern = "^[a-zA-Z][a-zA-Z0-9+.-]+:")
        private val WIKI_LINK = Regex(pattern = "!?\\[\\[([^\\]\\n]+)]]")
        private val MARKDOWN_LINK = Regex(pattern = "!?\\[[^\\]\\n]*]\\([^)\\n]*\\)")
        private val AUTOLINK = Regex(pattern = "<[^>\\s]+>")
        private val WEB_ADDRESS = Regex(pattern = "[a-zA-Z][a-zA-Z0-9+.-]*://\\S+")
    }
}
