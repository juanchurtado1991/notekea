package app.notekea.core.domain.markdown

/**
 * Follows fenced code blocks line by line as CommonMark does, also inside quotes and list items. Every Markdown reader
 * uses it, so they agree on what is code.
 */
class FenceTracker {
    private var fence: String? = null
    private var fenceIndent = 0

    /** Where the text of the list item read last starts: a fence indented up to it is the item's, any deeper is not. */
    var listContent = 0
        private set

    val isOpen: Boolean get() = fence != null

    /** Reads the line from [start] to [end] and tells whether it belongs to a code block, fence lines included. */
    fun read(text: CharSequence, start: Int = 0, end: Int = text.length): Boolean {
        val open = fence

        // A fence inside a quote (`> ````) or indented under a list item is code too: its sample tasks and tags
        // counted as the note's own (bug hunt K5). The quote marks and the indentation are read before the fence.
        val quoteEnd = quoteEndOf(text, start, end)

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

        // Deeper than three spaces past where a list item's text starts, a fence line is indented code, not a fence.
        val isOpening = mark != null && indent <= listContent + MAX_CLOSING_INDENT

        if (open == null) {
            fence = mark?.takeIf { isOpening }
            fenceIndent = indent
        } else if (mark != null) {
            val isClosing = closes(line, mark, open, indent)
            if (isClosing) fence = null
        }

        return open != null || fence != null
    }

    // A list item's marker sets where its text starts; a line with less indent than that ends the item.
    private fun followList(text: CharSequence, at: Int, end: Int, indent: Int) {
        if (at >= end) return

        val marker = LIST_MARKER.find(
            text.subSequence(at, end)
        )

        listContent = when {
            marker != null -> indent + marker.value.length
            indent < listContent -> 0
            else -> listContent
        }
    }

    /** Where the line's leading `>` marks end, or [start] when it has none. */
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

    // A closing fence may be indented up to three spaces more than its opening one; deeper, it is the block's text.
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
