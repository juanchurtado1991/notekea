package app.notekea.editor.presentation.reading

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.StringPatterns.NEW_LINE
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.WebAddress
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.StudyDeck
import app.notekea.core.notes.domain.links.EmbedTarget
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
            .joinToString(NEW_LINE) { line ->
                if (fences.read(line)) line else linkLine(line)
            }
    }

    fun classify(uri: String): ReadLink? = when {
        uri.startsWith(TAG_SCHEME) -> {
            ReadLink.Tag(
                percentDecoded(uri.removePrefix(TAG_SCHEME))
            )
        }

        uri.startsWith(FILE_SCHEME) -> {
            ReadLink.File(fileOf(uri).first)
        }

        uri.startsWith(SCHEME) -> {
            ReadLink.Note(
                percentDecoded(uri.removePrefix(SCHEME)),
                LinkKind.WIKI
            )
        }

        MarkdownPatterns.isOwnNoteTarget(uri) -> {
            null
        }

        OTHER_SCHEME.containsMatchIn(uri) -> {
            ReadLink.External(uri)
        }

        else -> {
            ReadLink.Note(
                MarkdownPatterns.noteOfTarget(uri),
                LinkKind.MARKDOWN_ENCODED
            )
        }
    }

    /** Where one link leads, as a note writes it ([written], with its marks); null for a heading of the same note. */
    fun linkOf(written: String): ReadLink? {
        val alone = MarkdownPatterns.unbracketed(written)
        if (WebAddress.BARE.matches(alone)) return ReadLink.External(alone)

        val link = MarkdownPatterns.MARKDOWN_LINK.findAll(linkLine(written)).lastOrNull()

        val address = link?.groupValues?.get(TARGET_GROUP).orEmpty()
        return address.takeIf { it.isNotBlank() }?.let { classify(it) }
    }

    /** Rewrites the tags and wiki links of one line that are not inside inline code. */
    private fun linkLine(line: String): String {
        val withTags = tagLine(line)

        val code = MarkdownPatterns.INLINE_CODE
            .findAll(input = withTags)
            .map { it.range }
            .toList()

        return MarkdownPatterns.WIKI_LINK.replace(withTags) { match ->
            val inCode = code.any {
                it.first <= match.range.first && match.range.last <= it.last
            }

            val (target, label) = MarkdownPatterns.wikiPartsOf(match)

            when {
                inCode -> {
                    match.value
                }

                match.groupValues[1] == MarkdownPatterns.EMBED_MARK &&
                    EmbedTarget.isFile(target) -> {
                    fileEmbed(
                        target.trim(),
                        label
                    )
                }

                // Unescaped ([MarkdownPatterns.wikiPartsOf]), or a table's `[[A\|b]]` would lead to a note `A\`.
                else -> {
                    markdownLink(target, label) ?: match.value
                }
            }
        }
    }

    /** Rewrites each `#tag` of one line as a link, leaving alone those inside code, links and web addresses. */
    private fun tagLine(line: String): String {
        val protected = listOf(
            MarkdownPatterns.INLINE_CODE,
            MarkdownPatterns.WIKI_LINK,
            MarkdownPatterns.MARKDOWN_LINK,
            WebAddress.BRACKETED_ANY,
            WEB_ADDRESS
        ).flatMap { pattern ->
            pattern.findAll(input = line).map { it.range }
        }

        return MarkdownSyntax.TAG.replace(line) { match ->
            val isProtected = protected.any {
                it.first <= match.range.first && match.range.last <= it.last
            }

            val isDeckTag = match.groupValues[1].equals(StudyDeck.TAG, true)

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
                        match.value,
                        TAG_SCHEME + encoded(match.groupValues[1])
                    )
                }
            }
        }
    }

    /** `Arepas#Dough|the arepas` → `[the arepas](notekea:Arepas)`; null for a link to a heading of this note. */
    private fun markdownLink(written: String, label: String?): String? {
        val shown = (label ?: written).trim()

        val target = MarkdownPatterns.noteOfTarget(written, true).trim()

        if (target.isEmpty()) return null

        val escaped = shown.replace(
            MarkdownSyntax.LINK_TEXT_CLOSE,
            ESCAPED_LINK_TEXT_CLOSE
        )

        return link(
            escaped,
            SCHEME + encoded(target)
        )
    }

    /**
     * A file embedded in a paragraph or a table cell: an image becomes a Markdown image (`photo.png|80` →
     * `![photo.png](notekea-file:photo.png?width=80)`), drawn at that width; any other file a link that
     * opens it (`menu.pdf|The menu` → `[The menu](notekea-file:menu.pdf)`).
     */
    private fun fileEmbed(target: String, afterPipe: String?): String {
        val option = afterPipe?.trim() ?: target

        val width = option
            .takeIf {
                WIDTH.matches(it)
            }?.substringBefore(delimiter = WIDTH_HEIGHT_SEPARATOR)

        val label = if (width != null || option == target) target else option
        val address = FILE_SCHEME + encoded(target)

        if (AttachmentKind.of(name = target) != AttachmentKind.IMAGE) {
            return link(label, address)
        }

        return MarkdownPatterns.EMBED_MARK + link(
            label,
            address + (
                width
                    ?.let {
                        WIDTH_QUERY + it
                    }.orEmpty()
            )
        )
    }

    /** The file and the width a file address of [prepare] names, from `notekea-file:photo.png?width=80`. */
    fun fileOf(address: String): Pair<String, Int?> {
        val written = address.removePrefix(FILE_SCHEME)
        val target = percentDecoded(written.substringBefore(WIDTH_QUERY))

        val width = written.substringAfter(
            WIDTH_QUERY,
            StringPatterns.EMPTY
        )

        return target to width.toIntOrNull()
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
        .joinToString(StringPatterns.EMPTY) { byte ->
            val char = (byte.toInt() and BYTE_MASK).toChar()

            val isUnreserved = byte >= 0 && (char.isLetterOrDigit() || char in UNRESERVED)

            if (isUnreserved) {
                char.toString()
            } else {
                PERCENT + (byte.toInt() and BYTE_MASK)
                    .toString(radix = HEX_RADIX)
                    .uppercase()
                    .padStart(HEX_DIGITS, StringPatterns.ZERO_CHAR)
            }
        }

    companion object {
        private const val TARGET_GROUP = 3

        /** The address scheme of a link to a note, as rewritten by [prepare]. */
        const val SCHEME = "notekea:"

        /** The address scheme of a link to a file embedded in a paragraph, as rewritten by [prepare]. */
        const val FILE_SCHEME = "notekea-file:"

        /** The address scheme of a link to search a tag, as rewritten by [prepare]. */
        const val TAG_SCHEME = "notekea-tag:"
        private const val BYTE_MASK = 0xFF
        private const val WIDTH_HEIGHT_SEPARATOR = "x"
        private const val WIDTH_QUERY = "?width="
        private val WIDTH = Regex("\\d{1,5}(?:x\\d{1,5})?")
        private const val ESCAPED_LINK_TEXT_CLOSE = "\\]"
        private const val HEX_DIGITS = 2
        private const val PERCENT = "%"
        private const val HEX_RADIX = 16
        private const val UNRESERVED = "-._~/"
        private val OTHER_SCHEME = Regex("^[a-zA-Z][a-zA-Z0-9+.-]+:")
        private val WEB_ADDRESS = Regex("[a-zA-Z][a-zA-Z0-9+.-]*://\\S+")
    }
}
