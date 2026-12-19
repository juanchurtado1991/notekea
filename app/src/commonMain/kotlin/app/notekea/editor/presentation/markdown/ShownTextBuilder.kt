package app.notekea.editor.presentation.markdown

import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.markdown.ListGlyphs

/**
 * Builds the [ShownText] of the note's window: without the Markdown marks, a list's being a dot, a number or a box. The
 * last one built is kept while its text stays the same: the cursor moving in it changes nothing, and the field does
 * not lay its text out again.
 */
class ShownTextBuilder(private val highlighter: MarkdownHighlighter = MarkdownHighlighter()) {
    private var lastMarks = ShownMarks.HIDDEN
    private var last: ShownText? = null

    fun of(note: CharSequence, window: TextRange, marks: ShownMarks): ShownText {
        val source = note.substring(startIndex = window.min, endIndex = window.max)

        last
            ?.takeIf {
                it.source == source &&
                    it.window == window &&
                    marks == lastMarks
            }
            ?.let {
                return it
            }

        lastMarks = marks
        return build(source = source, window = window, marks = marks).also { last = it }
    }

    private fun build(source: String, window: TextRange, marks: ShownMarks): ShownText {
        val reading = highlighter.read(
            text = source,
            hasLineMarks = marks != ShownMarks.HIDDEN_IN_CELL
        )

        if (marks == ShownMarks.WRITTEN) {
            return ShownText(source = source, window = window, styled = reading.spans)
        }

        val hidden = mutableListOf<IntRange>()
        val glyphs = mutableListOf<IndexedValue<Char>>()

        reading.elements.forEach {
            hidden += it.opening
            hidden += it.closing
        }

        reading.lineMarks.forEach {
            hideLineMark(source = source, mark = it, hidden = hidden, glyphs = glyphs)
        }

        return ShownText(
            source = source,
            window = window,
            hidden = merged(ranges = hidden).map {
                it.first + window.min..it.last + window.min
            },
            glyphs = glyphs.map {
                IndexedValue(
                    index = it.index + window.min,
                    value = it.value
                )
            },
            elements = reading.elements.map { it.movedBy(offset = window.min) },
            lineMarks = reading.lineMarks.map { it.movedBy(offset = window.min) },
            // A list's number is the text's color, as it is drawn, and no other mark is left to style.
            styled = reading.spans.filter { it.kind != HighlightKind.MARKER }
        )
    }

    /**
     * A heading's and a quote's marks are hidden; a list's is a dot, or nothing before a task's box, which the editor
     * draws over its brackets; a callout's type leaves room for its icon.
     */
    private fun hideLineMark(
        source: String,
        mark: LineMark,
        hidden: MutableList<IntRange>,
        glyphs: MutableList<IndexedValue<Char>>
    ) {
        if (mark.isHeading) {
            hidden += mark.start until mark.end
            return
        }

        hidden += mark.start until mark.quoteEnd

        if (mark.callout != null) {
            ShownText.ICON_ROOM.forEachIndexed { index, glyph ->
                glyphs += IndexedValue(
                    index = mark.quoteEnd + index,
                    value = glyph
                )
            }

            hidden += mark.quoteEnd + ShownText.ICON_ROOM.length until mark.end
            return
        }

        val list = (mark.quoteEnd until mark.end).firstOrNull {
            !source[it].isWhitespace()
        } ?: return

        (mark.quoteEnd until list).forEach {
            glyphs += IndexedValue(index = it, value = ListGlyphs.INDENT)
        }

        if (source[list] !in LIST_MARKS) return

        val box = source
            .indexOf(char = TASK_BOX_START, startIndex = list)
            .takeIf {
                it in list until mark.end
            }

        if (box == null) {
            glyphs += IndexedValue(index = list, value = ListGlyphs.BULLET)
        } else {
            hidden += list until box

            // As the drawn list has it: the box is drawn over the brackets, as wide as they are.
            if (source[box + 1] == 'X') {
                glyphs += IndexedValue(
                    index = box + 1,
                    value = 'x'
                )
            }
        }
    }

    /** [ranges] in the text's order, with the ones that touch or overlap joined and the empty ones left out. */
    private fun merged(ranges: List<IntRange>): List<IntRange> {
        val joined = mutableListOf<IntRange>()

        ranges
            .filter {
                !it.isEmpty()
            }
            .sortedBy { it.first }
            .forEach { range ->
                val before = joined.lastOrNull()

                if (before != null && range.first <= before.last + 1) {
                    joined[joined.lastIndex] = before.first..maxOf(before.last, range.last)
                } else {
                    joined += range
                }
            }

        return joined
    }

    private companion object {
        const val LIST_MARKS = "-*+"
        const val TASK_BOX_START = '['
    }
}
