package app.notekea.editor.presentation.markdown

import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.StringPatterns

/**
 * What the keys do to the marks [shown] hides. The cursor stands after a line's marks, and beside a format's: before
 * its opening one, or before its closing one, where typing goes on in the format. A deletion takes a format's marks
 * with the last of its text, never one of them alone.
 */
internal class MarkEditing(private val shown: ShownText) {
    private val window = shown.window

    /** Where a [selection] made with the keys or the mouse is left; in the field, hidden marks are one place. */
    fun settled(selection: TextRange): TextRange {
        val isOnePlace =
            shown.toShown(offset = selection.min) == shown.toShown(offset = selection.max)

        if (isOnePlace) return TextRange(index = cursorAt(offset = selection.min))

        return TextRange(
            start = afterLineMark(offset = selection.start),
            end = afterLineMark(offset = selection.end)
        )
    }

    /** The edit for [text] typed at [offset]; null when it goes where it was typed. */
    fun insertion(offset: Int, text: String): MarkEdit? {
        val mark = shown.lineMarkAt(offset = offset)

        val isAboveHeading =
            mark?.isHeading == true &&
                text == StringPatterns.NEW_LINE &&
                charAt(offset = mark.end)?.isWhitespace() == false

        // Enter before a heading's text leaves a line above it: the marks go down with the text.
        if (mark != null && isAboveHeading) {
            return MarkEdit(insertAt = mark.start, inserted = text, cursorAfter = mark.end)
        }

        val tag = shown.elements.firstOrNull {
            it.isUnseen && offset in it.start..it.end
        }

        val file = shown.elements.firstOrNull {
            it.isFile && offset in it.start + 1 until it.end
        }

        val place = when {
            tag != null -> tag.end

            // Typing in a file's name would lose the file.
            file != null -> file.end

            else -> afterOpening(offset = afterLineMark(offset = offset))
        }

        val isTagTouched =
            tag != null &&
                charAt(offset = place - 1)?.isWhitespace() == false &&
                text.firstOrNull()?.isWhitespace() == false

        val inserted = if (isTagTouched) StringPatterns.SPACE + text else text

        return MarkEdit(insertAt = place, inserted = inserted).takeIf {
            place != offset || inserted != text
        }
    }

    /**
     * The edit for the text from [start] to [end] deleted and [text] written in its place. A key's own deletion (not
     * [isSelection]) names the marks beside the character too, which stay.
     */
    fun replacement(start: Int, end: Int, text: String, isSelection: Boolean): MarkEdit {
        val chosen = if (isSelection) start until end else withoutHiddenEnds(start, end)
        val range = withWholeFiles(range = chosen)

        if (range.all { shown.isHidden(offset = it) }) {
            return MarkEdit(insertAt = cursorAt(offset = start), inserted = text)
        }

        val gone = BooleanArray(size = window.length) {
            window.min + it in range
        }

        shown.elements.forEach { element ->
            val isGone = isGone(element = element, range = range, text = text)
            (element.opening + element.closing).forEach { gone[it - window.min] = isGone }
        }

        shown.lineMarks.forEach { mark ->
            val isGone = isGone(mark = mark, range = range, text = text, isSelection = isSelection)
            (mark.start until mark.end).forEach { gone[it - window.min] = isGone }
        }

        if (text.isEmpty()) join(gone = gone)

        val first = range.firstOrNull {
            !shown.isHidden(offset = it) && gone[it - window.min]
        } ?: range.first

        val cursor = if (text.isEmpty()) afterKeptMark(offset = first, gone = gone) else first

        return MarkEdit(
            insertAt = first,
            deleted = rangesOf(gone = gone),
            inserted = text,
            cursorAfter = cursor
        )
    }

    /** [range] with all of each file it takes a part of: less of its name would be another file. */
    private fun withWholeFiles(range: IntRange): IntRange {
        val files = shown.elements.filter { file ->
            file.isFile && (file.contentStart until file.contentEnd).any { it in range }
        }

        val start = minOf(range.first, files.minOfOrNull { it.start } ?: range.first)

        val last = maxOf(
            range.last,
            files.maxOfOrNull {
                it.end - 1
            } ?: range.last
        )

        return start..last
    }

    /** Whether the marks of [element] go with the text in [range]: when none of its own text is left. */
    private fun isGone(element: MarkdownElement, range: IntRange, text: String): Boolean {
        if (element.isUnseen) return isAllAround(element = element, range = range)

        val isTypedOver =
            text.isNotEmpty() &&
                StringPatterns.NEW_LINE !in text &&
                !element.isLink &&
                range.first >= element.start &&
                range.last < element.end

        if (isTypedOver) return false
        if (element.contentStart == element.contentEnd) return element.start in range

        return (element.contentStart until element.contentEnd).all {
            it in range || shown.isHidden(offset = it)
        }
    }

    /** A tag that is not shown goes only with the text at both its sides, or with the whole text. */
    private fun isAllAround(element: MarkdownElement, range: IntRange): Boolean {
        val isAll = range.first <= window.min && range.last >= window.max - 1
        return isAll || (element.start - 1 in range && element.end in range)
    }

    /** Whether the marks opening a line go: when the line is selected whole, or joins the end of another. */
    private fun isGone(
        mark: LineMark,
        range: IntRange,
        text: String,
        isSelection: Boolean
    ): Boolean {
        val isPast = range.last >= mark.end
        val isJoined = mark.start - 1 in range

        if (!isJoined) {
            return isSelection &&
                range.first <= mark.start &&
                isPast
        }

        val before = range.first - 1

        val isAfterText =
            before >= window.min && charAt(offset = before) != StringPatterns.NEW_LINE_CHAR

        val isOnOther = (isAfterText || text.isNotEmpty()) &&
            !text.endsWith(suffix = StringPatterns.NEW_LINE)

        return isPast || isOnOther
    }

    /** Two parts of one format that a deletion brings together become one: `**a**` and `**b**` are `**ab**`. */
    private fun join(gone: BooleanArray) {
        shown
            .elements
            .sortedBy { it.start }
            .zipWithNext()
            .forEach { (before, after) ->
                val between = before.end until after.start

                val isBroughtTogether =
                    before.kind == after.kind &&
                        before.kind.isFormat &&
                        !between.isEmpty() &&
                        written(range = before.closing) == written(range = after.opening) &&
                        between.all { gone[it - window.min] }

                if (isBroughtTogether) {
                    (before.closing + after.opening).forEach { gone[it - window.min] = true }
                }
            }
    }

    private fun rangesOf(gone: BooleanArray): List<IntRange> {
        val ranges = mutableListOf<IntRange>()

        gone.forEachIndexed { index, isGone ->
            val offset = window.min + index
            val last = ranges.lastOrNull()

            when {
                !isGone -> {}
                last?.last == offset - 1 -> ranges[ranges.lastIndex] = last.first..offset
                else -> ranges += offset..offset
            }
        }

        return ranges
    }

    private fun withoutHiddenEnds(start: Int, end: Int): IntRange {
        val seen = (start until end).filter {
            !shown.isHidden(offset = it)
        }

        return if (seen.isEmpty()) start until end else seen.first()..seen.last()
    }

    /** The cursor's place among the hidden marks that start at [offset]. */
    private fun cursorAt(offset: Int): Int {
        shown.lineMarkAt(offset = offset)?.let {
            return it.end
        }

        var place = offset

        shown
            .elements
            .filter { it.isLeftWhole }
            .sortedBy { it.end }
            .forEach {
                val isAtEnd = place in it.contentEnd until it.end
                val isAtUnseen = it.isUnseen && place in it.opening
                val isPassed = isAtEnd || isAtUnseen
                if (isPassed) place = it.end
            }

        return place
    }

    private fun afterLineMark(offset: Int): Int = shown
        .lineMarks
        .firstOrNull {
            offset in it.start until it.end
        }
        ?.end ?: offset

    /** [offset], or the near side of a mark it is in the middle of. */
    private fun afterOpening(offset: Int): Int {
        val element = shown.elements.firstOrNull {
            offset in it.start + 1 until it.contentStart || offset in it.contentEnd + 1 until it.end
        } ?: return offset

        return if (offset < element.contentStart) element.contentStart else element.end
    }

    /** After the marks that now open the line at [offset], where all the text up to them went. */
    private fun afterKeptMark(offset: Int, gone: BooleanArray): Int {
        val mark = shown.lineMarks.firstOrNull { it.start >= offset } ?: return offset

        val isNext = !gone[mark.start - window.min] &&
            (offset until mark.start).all { gone[it - window.min] }

        return if (isNext) mark.end else offset
    }

    private fun charAt(offset: Int): Char? = shown.source.getOrNull(index = offset - window.min)

    private fun written(range: IntRange): String = shown.source.substring(
        startIndex = range.first - window.min,
        endIndex = range.last + 1 - window.min
    )
}
