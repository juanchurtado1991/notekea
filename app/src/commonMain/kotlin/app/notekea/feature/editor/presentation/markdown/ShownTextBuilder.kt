package app.notekea.feature.editor.presentation.markdown

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.markdown.ListGlyphs
import app.notekea.core.common.markdown.MarkdownSyntax

/** The last one built is kept while its text is the same, so moving the cursor causes no new layout. */
class ShownTextBuilder(private val highlighter: MarkdownHighlighter = MarkdownHighlighter()) {
    private var lastMarks = ShownMarks.HIDDEN
    private var last: ShownText? = null

    fun of(note: CharSequence, window: TextRange, marks: ShownMarks): ShownText {
        val source = note.substring(window.min, window.max)

        last
            ?.takeIf {
                it.source == source &&
                    it.window == window &&
                    marks == lastMarks
            }?.let {
                return it
            }

        lastMarks = marks
        return build(source = source, window = window, marks = marks).also { last = it }
    }

    private fun build(source: String, window: TextRange, marks: ShownMarks): ShownText {
        val reading = highlighter.read(source, marks != ShownMarks.HIDDEN_IN_CELL)

        if (marks == ShownMarks.WRITTEN) {
            return ShownText(source, window, styled = reading.spans)
        }

        val hidden = mutableListOf<IntRange>()
        val glyphs = mutableListOf<IndexedValue<Char>>()

        reading.elements.forEach {
            hidden += it.opening
            hidden += it.closing
        }

        reading.lineMarks.forEach {
            hideLineMark(source, it, hidden, glyphs)
        }

        return ShownText(
            source,
            window,
            merged(ranges = hidden).map {
                it.first + window.min..it.last + window.min
            },
            glyphs.map {
                IndexedValue(it.index + window.min, it.value)
            },
            reading.elements.map { it.movedBy(window.min) },
            reading.lineMarks.map { it.movedBy(window.min) },
            reading.spans.filter { it.kind != HighlightKind.MARKER }
        )
    }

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
            ListGlyphs.ICON_ROOM.forEachIndexed { index, glyph ->
                glyphs += IndexedValue(mark.quoteEnd + index, glyph)
            }

            hidden += mark.quoteEnd + ListGlyphs.ICON_ROOM.length until mark.end
            return
        }

        val list = (mark.quoteEnd until mark.end).firstOrNull {
            !source[it].isWhitespace()
        } ?: return

        (mark.quoteEnd until list).forEach {
            glyphs += IndexedValue(it, ListGlyphs.INDENT)
        }

        if (!ListGlyphs.isBullet(source[list])) return

        val box = source
            .indexOf(char = TASK_BOX_START, startIndex = list)
            .takeIf {
                it in list until mark.end
            }

        if (box == null) {
            glyphs += IndexedValue(list, ListGlyphs.BULLET)
        } else {
            hidden += list until box
            glyphs += IndexedValue(box + 1, MarkdownSyntax.TASK_OPEN_STATE)
        }
    }

    private fun merged(ranges: List<IntRange>): List<IntRange> {
        val joined = mutableListOf<IntRange>()

        ranges
            .filter {
                !it.isEmpty()
            }.sortedBy { it.first }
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
        const val TASK_BOX_START = '['
    }
}
