package app.notekea.core.notes.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks.Companion.BYTE_ORDER_MARK

/**
 * [header] (byte order mark and frontmatter, as stored) is never touched by the editor; [body] always uses `\n`.
 * [usesCrLf] when the file used `\r\n` throughout, so [toText] writes them back.
 */
data class NoteDocument(
    val header: String,
    val body: String,
    val usesCrLf: Boolean
) {
    /**
     * A header whose closing `---` ended the file gets a line break before a body typed after it, so the frontmatter
     * stays one.
     */
    fun toText(): String {
        val text = if (usesCrLf) {
            body.replace(LF, CRLF)
        } else {
            body
        }

        return header + breakBeforeBody() + text
    }

    /** With [text] as the body's last paragraph, a blank line after what is there. */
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

        /**
         * Frontmatter as Obsidian reads it: the first line is `---` and a later line is `---` (trailing spaces
         * allowed); anything else is body.
         */
        fun fromText(text: String): NoteDocument {
            val start = if (text.startsWith(BYTE_ORDER_MARK)) BYTE_ORDER_MARK.length else 0

            val headerEnd = frontmatterEnd(text, start) ?: start

            val body = text.substring(headerEnd)

            val header = text.substring(0, headerEnd)
            val lineBreaks = body.count { it == NEW_LINE_CHAR }

            // A body without a line break of its own follows the header's: a CRLF note with a one-line body would get
            // LF lines typed after it, mixed line endings.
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

        // How many times the part occurs in the text, counted without splitting it.
        private fun countOf(text: String, part: String): Int {
            var count = 0
            var index = text.indexOf(part)

            while (index >= 0) {
                count++

                index = text.indexOf(
                    part,
                    index + part.length
                )
            }

            return count
        }

        /** Where the frontmatter starting at [start] ends (after its closing line's break), or null. */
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
