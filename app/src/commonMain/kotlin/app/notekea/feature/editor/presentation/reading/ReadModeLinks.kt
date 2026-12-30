package app.notekea.feature.editor.presentation.reading

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.StringPatterns.NEW_LINE
import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.common.markdown.EmbedOption
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.MarkdownCode
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.common.markdown.WebAddress
import app.notekea.core.notes.domain.attachments.AttachmentKind
import app.notekea.core.notes.domain.cards.StudyDeck
import app.notekea.core.notes.domain.links.EmbedTarget
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.percentDecoded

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
            ReadLink.Tag(percentDecoded(uri.removePrefix(TAG_SCHEME)))
        }

        uri.startsWith(FILE_SCHEME) -> {
            ReadLink.File(fileOf(uri).first)
        }

        uri.startsWith(SCHEME) -> {
            ReadLink.Note(percentDecoded(uri.removePrefix(SCHEME)), LinkKind.WIKI)
        }

        MarkdownPatterns.isOwnNoteTarget(uri) -> {
            null
        }

        OTHER_SCHEME.containsMatchIn(uri) -> {
            ReadLink.External(uri)
        }

        else -> {
            ReadLink.Note(MarkdownPatterns.noteOfTarget(uri), LinkKind.MARKDOWN_ENCODED)
        }
    }

    fun linkOf(written: String): ReadLink? {
        val alone = MarkdownPatterns.unbracketed(written)
        if (WebAddress.BARE.matches(alone)) return ReadLink.External(alone)

        val link = MarkdownPatterns.MARKDOWN_LINK.findAll(linkLine(written)).lastOrNull()

        val address = link?.groupValues?.get(TARGET_GROUP).orEmpty()
        return address.takeIf { it.isNotBlank() }?.let { classify(it) }
    }

    private fun linkLine(line: String): String {
        val withTags = tagLine(line)

        val code = MarkdownCode.inlineRangesOf(withTags)

        return MarkdownPatterns.WIKI_LINK.replace(withTags) { match ->
            val inCode = MarkdownCode.isWithin(match.range, code)

            val (target, label) = MarkdownPatterns.wikiPartsOf(match)

            when {
                inCode -> {
                    match.value
                }

                match.groupValues[1] == MarkdownPatterns.EMBED_MARK &&
                    EmbedTarget.isFile(target) -> {
                    fileEmbed(target.trim(), label)
                }

                // Unescaped, or a table's `[[A\|b]]` would lead to a note `A\`.
                else -> {
                    markdownLink(target, label) ?: match.value
                }
            }
        }
    }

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
            val isProtected = MarkdownCode.isWithin(match.range, protected)

            val isDeckTag = match.groupValues[1].equals(StudyDeck.TAG, true)

            when {
                isProtected -> {
                    match.value
                }

                isDeckTag -> {
                    StringPatterns.EMPTY
                }

                else -> {
                    link(match.value, TAG_SCHEME + encoded(match.groupValues[1]))
                }
            }
        }
    }

    private fun markdownLink(written: String, label: String?): String? {
        val shown = (label ?: written).trim()

        val target = MarkdownPatterns.noteOfTarget(written, true).trim()

        if (target.isEmpty()) return null

        val escaped = shown.replace(MarkdownSyntax.LINK_TEXT_CLOSE, ESCAPED_LINK_TEXT_CLOSE)

        return link(escaped, SCHEME + encoded(target))
    }

    private fun fileEmbed(target: String, afterPipe: String?): String {
        val option = EmbedOption.ofWiki(afterPipe)
        val label = option.caption?.trim() ?: target
        val address = FILE_SCHEME + encoded(target)

        if (AttachmentKind.of(name = target) != AttachmentKind.IMAGE) {
            return link(label, address)
        }

        return MarkdownPatterns.EMBED_MARK + link(
            label,
            address + (
                option
                    .width
                    ?.let {
                        WIDTH_QUERY + it
                    }.orEmpty()
            )
        )
    }

    fun fileOf(address: String): Pair<String, Int?> {
        val written = address.removePrefix(FILE_SCHEME)
        val target = percentDecoded(written.substringBefore(WIDTH_QUERY))

        val width = written.substringAfter(WIDTH_QUERY, StringPatterns.EMPTY)

        return target to width.toIntOrNull()
    }

    private fun link(
        text: String,
        address: String
    ): String = MarkdownSyntax.LINK_TEXT_OPEN + text + MarkdownSyntax.LINK_TEXT_CLOSE +
        MarkdownSyntax.LINK_TARGET_OPEN +
        address + MarkdownSyntax.LINK_TARGET_CLOSE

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

        const val SCHEME = "notekea:"

        const val FILE_SCHEME = "notekea-file:"

        const val TAG_SCHEME = "notekea-tag:"
        private const val BYTE_MASK = 0xFF
        private const val WIDTH_QUERY = "?width="
        private const val ESCAPED_LINK_TEXT_CLOSE = "\\]"
        private const val HEX_DIGITS = 2
        private const val PERCENT = "%"
        private const val HEX_RADIX = 16
        private const val UNRESERVED = "-._~/"
        private val OTHER_SCHEME = Regex("^[a-zA-Z][a-zA-Z0-9+.-]+:")
        private val WEB_ADDRESS = Regex("[a-zA-Z][a-zA-Z0-9+.-]*://\\S+")
    }
}
