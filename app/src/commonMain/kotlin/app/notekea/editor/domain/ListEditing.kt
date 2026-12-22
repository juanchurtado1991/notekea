package app.notekea.editor.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.StringPatterns.NEW_LINE
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.ListLine
import app.notekea.core.notes.domain.TextEdit

/**
 * Lists and quotes as other editors edit them, one [TextEdit] per key, or null where the key keeps its usual meaning.
 * Enter adds the next item (or ends the list on an empty one) and continues a quote; Tab makes the selected items
 * children of the item above and Shift+Tab takes them back; Backspace right after a marker removes it.
 */
class ListEditing {
    fun edit(text: String, selectionStart: Int, selectionEnd: Int, action: ListAction): TextEdit? {
        val start = minOf(selectionStart, selectionEnd).coerceIn(0..text.length)
        val end = maxOf(selectionStart, selectionEnd).coerceIn(0..text.length)

        // The edit is worked out on the cursor's line first: Enter or Backspace in plain text, the usual case, never
        // reads the rest of the note. Only an edit found is checked against the code blocks above it.
        val edit = when (action) {
            ListAction.NEW_ITEM -> {
                if (start == end) {
                    newItem(text, start)
                } else {
                    null
                }
            }

            ListAction.INDENT -> {
                shift(text, start, end, true)
            }

            ListAction.OUTDENT -> {
                shift(text, start, end, false)
            }

            ListAction.REMOVE_MARKER -> {
                if (start == end) {
                    removeMarker(text, start)
                } else {
                    null
                }
            }
        } ?: return null

        return edit.takeUnless {
            isInCode(
                text,
                lineIndexOf(text, start)
            )
        }
    }

    private fun newItem(text: String, cursor: Int): TextEdit? {
        val lineStart = text.lineStartAt(cursor)

        val lineEnd = text.lineEndAt(cursor)

        val line = ListLine.of(
            text.substring(lineStart, lineEnd)
        )

        val markerEnd = lineStart + line.prefix.length + line.marker.length
        val isBeforeContent = (!line.isItem && !line.isQuote) || cursor < markerEnd
        if (isBeforeContent) return null

        if (line.content.isBlank()) {
            return TextEdit(
                lineStart,
                lineEnd,
                StringPatterns.EMPTY,
                lineStart,
                lineStart
            )
        }

        val next = NEW_LINE + line.prefix + (if (line.isItem) line.nextMarker() else StringPatterns.EMPTY)

        return TextEdit(cursor, cursor, next, cursor + next.length, cursor + next.length)
    }

    private fun removeMarker(text: String, cursor: Int): TextEdit? {
        val lineStart = text.lineStartAt(cursor)

        val lineEnd = text.lineEndAt(cursor)

        val line = ListLine.of(
            text.substring(lineStart, lineEnd)
        )

        val markerStart = lineStart + line.prefix.length
        val isOffMarker = !line.isItem || cursor != markerStart + line.marker.length
        if (isOffMarker) return null

        return TextEdit(markerStart, cursor, StringPatterns.EMPTY, markerStart, markerStart)
    }

    /** Tab and Shift+Tab: every list item the selection touches moves by the step the first one takes. */
    private fun shift(text: String, start: Int, end: Int, isIndent: Boolean): TextEdit? {
        val lines = text.split(NEW_LINE_CHAR)

        val first = lineIndexOf(text, start)

        val hasLastNewLine = end > start && text[end - 1] == NEW_LINE_CHAR

        val lastLineOffset = if (hasLastNewLine) {
            end - 1
        } else {
            end
        }

        val last = lineIndexOf(text, lastLineOffset)

        val items = (first..last).filter { ListLine.of(lines[it]).isItem }

        if (items.isEmpty()) return null
        val firstItem = ListLine.of(lines[items.first()])

        val target = if (isIndent) {
            childIndent(
                lines,
                items.first()
            )
        } else {
            parentIndent(
                lines,
                items.first()
            )
        } ?: firstItem.indent

        val step = target - firstItem.indent

        val shifted = lines.mapIndexed { index, line ->
            if (index in items) {
                shiftLine(line, step)
            } else {
                line
            }
        }

        val firstStart = lineStartOf(lines, first)

        val lastEnd = lineStartOf(lines = lines, index = last) + lines[last].length

        val replacement = shifted
            .subList(
                fromIndex = first,
                toIndex = last + 1
            ).joinToString(NEW_LINE)

        val newStart = mapOffset(
            text,
            lines,
            shifted,
            start,
            items,
            step
        )

        val newEnd = mapOffset(
            text,
            lines,
            shifted,
            end,
            items,
            step
        )

        return TextEdit(firstStart, lastEnd, replacement, newStart, newEnd)
    }

    /**
     * Where an item becomes a child: under the text of the nearest item above at its level; null when there is none.
     */
    private fun childIndent(lines: List<String>, index: Int): Int? {
        val item = ListLine.of(lines[index])

        val above = itemsAbove(
            lines = lines,
            index = index
        ).firstOrNull { it.indent <= item.indent } ?: return null

        return if (above.indent == item.indent) above.indent + above.textOffset else null
    }

    /** The level of the item's parent: the nearest item above that is less indented, or the left margin. */
    private fun parentIndent(lines: List<String>, index: Int): Int {
        val item = ListLine.of(lines[index])

        return itemsAbove(
            lines = lines,
            index = index
        ).firstOrNull { it.indent < item.indent }?.indent ?: 0
    }

    /** The items above [index] of the same list, nearest first: the list ends at a line that is not an item. */
    private fun itemsAbove(lines: List<String>, index: Int): List<ListLine> = (index - 1 downTo 0)
        .map { ListLine.of(lines[it]) }
        .takeWhile { it.isItem }

    private fun shiftLine(line: String, step: Int): String {
        val quote = ListLine.of(line).quote
        val item = line.removePrefix(quote)
        if (step >= 0) return quote + StringPatterns.SPACE.repeat(step) + item
        val removable = item.takeWhile { StringPatterns.isIndent(it) }.length
        return quote + item.substring(minOf(-step, removable))
    }

    /** [offset] in the text after the shift: moved with its line, and never into the indentation it lost. */
    private fun mapOffset(
        text: String,
        lines: List<String>,
        shifted: List<String>,
        offset: Int,
        items: List<Int>,
        step: Int
    ): Int {
        val index = lineIndexOf(text, offset)

        val column = offset - lineStartOf(lines, index)

        val moved = if (index in items) {
            column + (shifted[index].length - lines[index].length)
        } else {
            column
        }

        val bounded = if (index in items && step < 0) {
            moved.coerceAtLeast(0)
        } else {
            moved
        }

        return lineStartOf(
            lines = shifted,
            index = index
        ) + bounded.coerceIn(0..shifted[index].length)
    }

    private fun lineIndexOf(text: String, offset: Int): Int {
        var count = 0
        for (index in 0 until offset) if (text[index] == NEW_LINE_CHAR) count++
        return count
    }

    private fun lineStartOf(lines: List<String>, index: Int): Int = lines.take(n = index).sumOf {
        it.length + 1
    }

    /**
     * Whether line [index] of [text] is inside a fenced code block, between its fence lines, where list keys type as
     * usual. The lines are read in place.
     */
    private fun isInCode(text: String, index: Int): Boolean {
        val fences = FenceTracker()
        var isInside = false
        var lineStart = 0

        for (line in 0..index) {
            val lineEnd = text.lineEndAt(lineStart)
            val wasOpen = fences.isOpen
            fences.read(text, lineStart, lineEnd)
            isInside = wasOpen && fences.isOpen
            lineStart = lineEnd + 1
        }

        return isInside
    }
}
