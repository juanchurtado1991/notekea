package app.notekea.core.notes.domain.text

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks.Companion.BYTE_ORDER_MARK

/** [header] is never edited; [body] always uses `\n`, converted back on write when usesCrLf. */
data class NoteDocument(
    val header: String,
    val body: String,
    val usesCrLf: Boolean
) {
    fun toText(): String {
        val text = if (usesCrLf) {
            body.replace(LF, CRLF)
        } else {
            body
        }

        return header + breakBeforeBody() + text
    }

    fun withAppended(text: String): NoteDocument {
        val kept = body.trimEnd()
        val gap = if (kept.isEmpty()) StringPatterns.EMPTY else StringPatterns.BLANK_LINE
        return copy(body = kept + gap + text + LF)
    }

    private fun breakBeforeBody(): String = when {
        body.isEmpty() ||
            header.removePrefix(BYTE_ORDER_MARK).isEmpty() ||
            header.endsWith(LF) -> ""

        header.endsWith(CR) -> LF

        usesCrLf || header.contains(CRLF) -> CRLF

        else -> LF
    }

    companion object {
        private const val CR = '\r'
        private const val CRLF = StringPatterns.WINDOWS_NEW_LINE
        private const val LF = StringPatterns.NEW_LINE

        fun fromText(text: String): NoteDocument {
            val start = if (text.startsWith(BYTE_ORDER_MARK)) BYTE_ORDER_MARK.length else 0

            val headerEnd = frontmatterEnd(text, start) ?: start

            val body = text.substring(headerEnd)

            val header = text.substring(0, headerEnd)
            val lineBreaks = body.count { it == NEW_LINE_CHAR }

            // A CRLF note with a one-line body must not get LF lines typed after it.
            val usesCrLf = if (lineBreaks == 0) {
                header.contains(CRLF)
            } else {
                lineBreaks == countOf(body, CRLF)
            }

            val bodyWithLf = if (usesCrLf) {
                body.replace(CRLF, LF)
            } else {
                body
            }

            return NoteDocument(header, bodyWithLf, usesCrLf)
        }

        private fun countOf(text: String, part: String): Int {
            var count = 0
            var index = text.indexOf(part)

            while (index >= 0) {
                count++

                index = text.indexOf(part, index + part.length)
            }

            return count
        }

        private fun frontmatterEnd(text: String, start: Int): Int? {
            var lineStart = start
            var lineIndex = 0

            while (lineStart < text.length) {
                val newline = text.indexOf(NEW_LINE_CHAR, lineStart)

                val lineEnd = if (newline < 0) text.length else newline

                val line = text.substring(lineStart, lineEnd)

                val isDelimiter = FrontmatterBlocks.isDelimiter(line)
                if (lineIndex == 0 && !isDelimiter) return null

                if (lineIndex > 0 && isDelimiter) {
                    return if (newline < 0) text.length else newline + 1
                }

                if (newline < 0) return null
                lineStart = newline + 1
                lineIndex++
            }

            return null
        }
    }
}
