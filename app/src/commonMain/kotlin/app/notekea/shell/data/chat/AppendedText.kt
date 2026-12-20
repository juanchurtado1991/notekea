package app.notekea.shell.data.chat

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.TableRow

/**
 * A note's text with text added at its end, in the note's own line endings: after a blank line, after one line break
 * when a list item follows a list or a row a table, never inside a code block left open; under its headings as
 * [UnderHeadings] says.
 */
internal object AppendedText {
    private val LINE_END = Regex(pattern = "\\r?\\n")

    fun of(before: String, added: String): String = UnderHeadings.placed(
        before = before,
        added = added,
        atEnd = ::atEnd
    )

    // [added] after [before]'s last line.
    private fun atEnd(before: String, added: String): String {
        // A line feed alone in a CRLF note left its tasks unable to be ticked.
        val end = if ("\r\n" in before) "\r\n" else "\n"

        val text = added.trim().replace(regex = LINE_END, replacement = end)

        if (before.isBlank()) return text + end

        val kept = before.trimEnd()

        val last = kept.lines().last()

        val fence = openFenceOf(text = kept)

        // A list item under a list joins it; any other text after one would continue its last item.
        val isListed = LineMarks.of(line = last).isListItem && LineMarks.of(line = text).isListItem

        // A total row after the budget table started a new table after a blank line (held-out 2, 2026-12-12).
        val isRow = isRow(line = last) && isRow(line = text.lines().first())

        val gap = when {
            fence != null -> end + fence + end + end
            isListed || isRow -> end
            else -> end + end
        }

        return kept + gap + text + end
    }

    // A table's row, also in a quote.
    private fun isRow(line: String): Boolean {
        val quoted = line.substring(startIndex = LineMarks.of(line = line).blockStart)
        return TableRow.cellsOf(line = quoted) != null
    }

    // The fence that opened a code block still open at the text's end, to close it with; null when none is.
    private fun openFenceOf(text: String): String? {
        val fences = FenceTracker()
        var opened: String? = null

        text.lines().forEach { line ->
            val wasOpen = fences.isOpen
            fences.read(text = line)

            if (!wasOpen && fences.isOpen) {
                opened = MarkdownSyntax
                    .FENCE_LINE
                    .find(input = line.substring(startIndex = LineMarks.of(line = line).blockStart))
                    ?.groupValues
                    ?.get(index = 1)
            }
        }

        if (!fences.isOpen) return null

        return opened ?: MarkdownSyntax.FENCE
    }
}
