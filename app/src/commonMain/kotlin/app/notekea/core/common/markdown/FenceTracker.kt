package app.notekea.core.common.markdown

class FenceTracker {
    private var fence: String? = null
    private var fenceIndent = 0
    private var fenceQuotes = 0

    var listContent = 0
        private set

    val isOpen: Boolean get() = fence != null

    fun read(text: CharSequence, start: Int = 0, end: Int = text.length): Boolean {
        val quoteEnd = quoteEndOf(text, start, end)
        val quotes = (start until quoteEnd).count { text[it] == MarkdownSyntax.QUOTE_MARK }

        if (quotes < fenceQuotes) {
            fence = null
            fenceQuotes = 0
        }

        val open = fence

        val contentStart = (quoteEnd until end).firstOrNull {
            !text[it].isWhitespace()
        } ?: end

        if (open == null) {
            followList(
                text,
                contentStart,
                end,
                contentStart - quoteEnd
            )
        }

        val hasFence = (contentStart until end).any { MarkdownBlocks.isFenceChar(text[it]) }

        if (!hasFence) return open != null

        val line = text.subSequence(contentStart, end)

        val indent = contentStart - quoteEnd

        val mark = MarkdownSyntax.FENCE_LINE
            .find(line)
            ?.groupValues
            ?.get(index = 1)

        // More than three spaces past the list item's text, a fence line is indented code.
        val isOpening = mark != null && indent <= listContent + MAX_CLOSING_INDENT

        if (open == null) {
            fence = mark?.takeIf { isOpening }
            fenceIndent = indent
            fenceQuotes = if (fence == null) 0 else quotes
        } else if (mark != null) {
            val isClosing = closes(line, mark, open, indent)
            if (isClosing) {
                fence = null
                fenceQuotes = 0
            }
        }

        return open != null || fence != null
    }

    private fun followList(text: CharSequence, at: Int, end: Int, indent: Int) {
        if (at >= end) return

        val marker = LIST_MARKER.find(text.subSequence(at, end))

        listContent = when {
            marker != null -> indent + marker.value.length
            indent < listContent -> 0
            else -> listContent
        }
    }

    private fun quoteEndOf(text: CharSequence, start: Int, end: Int): Int {
        var quoteEnd = start
        var index = start

        while (index < end) {
            val char = text[index]

            when {
                char == MarkdownSyntax.QUOTE_MARK -> quoteEnd = index + 1
                !char.isWhitespace() -> break
            }

            index++
        }

        return quoteEnd
    }

    private fun closes(line: CharSequence, mark: String, open: String, indent: Int): Boolean =
        mark.first() == open.first() &&
            mark.length >= open.length &&
            indent <= fenceIndent + MAX_CLOSING_INDENT &&
            line.trim().length == mark.length

    private companion object {
        const val MAX_CLOSING_INDENT = 3
        val LIST_MARKER = Regex("^${MarkdownSyntax.LIST_MARKER_PATTERN}[ \\t]+")
    }
}
