package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.delete
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.editor.presentation.markdown.LineMark
import app.notekea.editor.presentation.markdown.MarkdownElement
import app.notekea.editor.presentation.markdown.ShownText

/**
 * The keys beside the marks the field hides, where the field itself finds nothing to move over or to delete: Right
 * leaves a format at its end, Left leaves a line at its text's start, Backspace there removes what the line is (a
 * heading, an item, a quote), and Enter inside a format ends it on its line and goes on with it on the next.
 */
internal class MarkKeys(private val page: EditorPageState) {
    /** False for a key that is not for the marks, or that another has still to handle. */
    fun onKey(event: KeyEvent): Boolean {
        val isIgnored =
            event.type != KeyEventType.KeyDown ||
                event.isAltPressed ||
                event.isMetaPressed

        if (isIgnored) return false
        val isAlone = !event.isCtrlPressed && !event.isShiftPressed
        val isCollapsed = page.buffer.selection.collapsed

        return when (event.key) {
            Key.DirectionRight -> {
                isAlone &&
                    isCollapsed &&
                    leaveFormat()
            }

            Key.DirectionLeft -> {
                (isCollapsed || event.isShiftPressed) && leaveLine(event)
            }

            Key.Backspace -> {
                isCollapsed && removeLineMark()
            }

            Key.Enter, Key.NumPadEnter -> {
                isCollapsed &&
                    !event.isCtrlPressed &&
                    splitFormat()
            }

            else -> {
                false
            }
        }
    }

    private fun leaveFormat(): Boolean {
        val cursor = page.buffer.selection.end
        val end = outside(page.shown, cursor)
        if (end != cursor) go(end)
        return end != cursor
    }

    /** Where the formats that end at the [cursor] end with their marks. */
    private fun outside(shown: ShownText, cursor: Int): Int = shown
        .elements
        .sortedBy { it.end }
        .fold(cursor) { place, element ->
            if (place in element.contentEnd until element.end) element.end else place
        }

    private fun leaveLine(event: KeyEvent): Boolean {
        val cursor = page.buffer.selection.end
        val mark = page.shown.lineMarkAt(cursor) ?: return false

        if (mark.start > 0) {
            go(
                mark.start - 1,
                event.isShiftPressed
            )
        }

        return true
    }

    private fun removeLineMark(): Boolean {
        val shown = page.shown
        val cursor = page.buffer.selection.end
        val mark = shown.lineMarkAt(cursor) ?: return false
        val range = removed(shown, mark)

        page.buffer.edit {
            delete(range.min, range.max)
            selection = TextRange(mark.end - range.length)
        }

        return true
    }

    /** What Backspace takes of a line's marks: the last of them, and a quote's line joins the one above it. */
    private fun removed(shown: ShownText, mark: LineMark): TextRange {
        val window = shown.window
        val isQuote = mark.quoteEnd > mark.start
        val hasMore = mark.end > mark.quoteEnd

        if (hasMore || !isQuote) {
            // An item keeps its indentation, so what is under another item stays under it.
            val marker = (mark.quoteEnd until mark.end).first {
                !shown.source[it - window.min].isWhitespace()
            }

            return TextRange(marker, mark.end)
        }

        val isUnderQuote = shown.lineMarks.any {
            it.quoteEnd > it.start &&
                it.start < mark.start &&
                shown.source
                    .substring(
                        startIndex = it.start - window.min,
                        endIndex = mark.start - window.min
                    ).count { char -> char == NEW_LINE_CHAR } == 1
        }

        return TextRange(
            if (isUnderQuote) mark.start - 1 else mark.start,
            mark.end
        )
    }

    /** Ends the formats around the cursor and opens them again after it, where Enter then breaks the line. */
    private fun splitFormat(): Boolean {
        val shown = page.shown
        val cursor = page.buffer.selection.end

        val around = shown
            .elements
            .filter {
                it.kind.isFormat && cursor in it.contentStart..it.contentEnd
            }.sortedBy { it.start }

        val link = shown.elements.firstOrNull {
            it.isLink && cursor in it.start + 1 until it.end
        }

        val start = around.firstOrNull { cursor == it.contentStart }?.start
        val end = outside(shown, cursor)

        when {
            link != null -> go(outside(shown, link.end))
            end != cursor -> go(end)
            start != null -> go(start)
            around.isNotEmpty() -> split(shown, around, cursor)
        }

        return false
    }

    private fun split(shown: ShownText, around: List<MarkdownElement>, cursor: Int) {
        fun written(range: IntRange) = shown.source.substring(
            range.first - shown.window.min,
            range.last + 1 - shown.window.min
        )

        val closing = around.asReversed().joinToString("") { written(it.closing) }
        val opening = around.joinToString("") { written(it.opening) }

        page.buffer.edit {
            replace(
                cursor,
                cursor,
                closing + opening
            )

            selection = TextRange(cursor + closing.length)
        }
    }

    private fun go(to: Int, isExtending: Boolean = false) = page.buffer.edit {
        selection = TextRange(
            if (isExtending) selection.start else to,
            to
        )
    }
}
