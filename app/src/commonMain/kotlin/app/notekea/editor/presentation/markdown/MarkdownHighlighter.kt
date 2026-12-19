package app.notekea.editor.presentation.markdown

import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * Finds what to highlight in a note's body, line by line, fast enough to run on every keystroke, and which marks belong
 * together ([MarkdownReading]). A quote's and a list's marks are [HighlightKind.MARKER], the rest of the syntax
 * [HighlightKind.SYNTAX]. Code and link targets are never searched for emphasis, highlights or tags.
 */
class MarkdownHighlighter {
    fun highlight(text: CharSequence): List<HighlightSpan> = read(text = text).spans

    /** [hasLineMarks] is false for a table's cell, where a line opens with no mark: a `- ` there is text. */
    fun read(text: CharSequence, hasLineMarks: Boolean = true): MarkdownReading {
        val spans = mutableListOf<HighlightSpan>()
        val elements = mutableListOf<MarkdownElement>()
        val lineMarks = mutableListOf<LineMark>()
        val fences = FenceTracker()
        var isInQuote = false
        var lineStart = 0

        while (lineStart <= text.length) {
            val newline = text.indexOf(char = NEW_LINE_CHAR, startIndex = lineStart)
            val lineEnd = if (newline < 0) text.length else newline
            val line = text.substring(startIndex = lineStart, endIndex = lineEnd)
            val isCode = fences.read(text = line)

            val opening = if (hasLineMarks) {
                LineOpening.of(line = line, isCode = isCode, isInQuote = isInQuote)
            } else {
                null
            }

            val from = opening?.length ?: 0
            isInQuote = opening?.isQuote == true
            opening?.let { lineMarks += it.mark(offset = lineStart) }

            if (isCode) {
                // Spaces ending a code line keep the text's font: in another, the cursor does not move past them.
                spans += HighlightSpan(
                    kind = HighlightKind.CODE_BLOCK,
                    start = lineStart + from,
                    end = lineStart + line.trimEnd().length
                )
            } else {
                opening?.let { spans += it.spans(line = line, offset = lineStart) }

                InlineMarkdown(line = line, offset = lineStart).read(from = from).let {
                    spans += it.spans
                    elements += it.elements
                }
            }

            if (newline < 0) break
            lineStart = newline + 1
        }

        return MarkdownReading(
            spans = spans.filter { it.end > it.start },
            elements = elements + codeElements(text = text),
            lineMarks = lineMarks
        )
    }

    /** The closed code blocks that start a line, whose marks are their two fence lines. */
    private fun codeElements(text: CharSequence): List<MarkdownElement> =
        codeBlocks(text = text).mapNotNull { block ->
            val contentStart = text.indexOf(char = NEW_LINE_CHAR, startIndex = block.first) + 1
            val contentEnd = text.lastIndexOf(char = NEW_LINE_CHAR, startIndex = block.last)

            val closing = text
                .substring(
                    startIndex = contentEnd + 1,
                    endIndex = block.last + 1
                )
                .trim()

            val mark = text[block.first]

            val isClosed =
                contentStart in 1..contentEnd &&
                    mark in FENCE_CHARS &&
                    closing.length >= MarkdownSyntax.FENCE.length &&
                    closing.all { it == mark }

            if (isClosed) {
                MarkdownElement(
                    kind = HighlightKind.CODE_BLOCK,
                    start = block.first,
                    contentStart = contentStart,
                    contentEnd = contentEnd,
                    end = block.last + 1
                )
            } else {
                null
            }
        }

    /** The fenced code blocks of [text], each from its opening fence to its closing one (or the end of the text). */
    fun codeBlocks(text: CharSequence): List<IntRange> {
        val blocks = mutableListOf<IntRange>()
        val fences = FenceTracker()
        var blockStart = 0
        var lineStart = 0

        while (lineStart <= text.length) {
            val newline = text.indexOf(char = NEW_LINE_CHAR, startIndex = lineStart)
            val lineEnd = if (newline < 0) text.length else newline
            val wasOpen = fences.isOpen
            fences.read(text = text, start = lineStart, end = lineEnd)
            if (wasOpen && !fences.isOpen) blocks += blockStart until lineEnd
            if (!wasOpen && fences.isOpen) blockStart = lineStart
            if (newline < 0) break
            lineStart = newline + 1
        }

        if (fences.isOpen) blocks += blockStart until text.length

        return blocks
    }

    private companion object {
        const val FENCE_CHARS = "`~"
    }
}
