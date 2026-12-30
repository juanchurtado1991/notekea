package app.notekea.feature.editor.presentation.markdown

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.StringPatterns

internal class MarkEditing(private val shown: ShownText) {
    private val window = shown.window

    fun settled(selection: TextRange): TextRange {
        val isOnePlace = shown.toShown(offset = selection.min) == shown.toShown(selection.max)

        if (isOnePlace) return TextRange(cursorAt(selection.min))

        return TextRange(afterLineMark(selection.start), afterLineMark(selection.end))
    }

    fun insertion(offset: Int, text: String): MarkEdit? {
        val mark = shown.lineMarkAt(offset)

        val isAboveHeading =
            mark?.isHeading == true &&
                text == StringPatterns.NEW_LINE &&
                charAt(offset = mark.end)?.isWhitespace() == false

        if (mark != null && isAboveHeading) {
            return MarkEdit(mark.start, inserted = text, cursorAfter = mark.end)
        }

        val tag = shown.elements.firstOrNull {
            it.isUnseen && offset in it.start..it.end
        }

        val file = shown.elements.firstOrNull {
            it.isFile && offset in it.start + 1 until it.end
        }

        val place = when {
            tag != null -> tag.end
            file != null -> file.end
            else -> afterOpening(afterLineMark(offset))
        }

        val isTagTouched =
            tag != null &&
                charAt(offset = place - 1)?.isWhitespace() == false &&
                text.firstOrNull()?.isWhitespace() == false

        val spaced = if (isTagTouched) StringPatterns.SPACE + text else text
        val edit = besideLink(MarkEdit(insertAt = place, inserted = spaced))

        return edit.takeIf {
            it.insertAt != offset || it.inserted != text
        }
    }

    fun replacement(start: Int, end: Int, text: String, isSelection: Boolean): MarkEdit {
        val chosen = if (isSelection) outsideLineMark(start) until end else withoutHiddenEnds(start, end)

        if (chosen.all { isMark(it) }) {
            return besideLink(MarkEdit(afterOpening(cursorAt(start)), inserted = text))
        }

        val range = withWholeFiles(chosen)

        val gone = BooleanArray(window.length) {
            window.min + it in range
        }

        shown.elements.forEach { element ->
            val isGone = isGone(element, range, text)
            (element.opening + element.closing).forEach { gone[it - window.min] = isGone }
        }

        shown.lineMarks.forEach { mark ->
            val isGone = isGone(mark, range, text, isSelection)
            (mark.start until mark.end).forEach { gone[it - window.min] = isGone }
        }

        if (StringPatterns.NEW_LINE !in text) join(gone)

        val first = range.firstOrNull {
            !shown.isHidden(it) && gone[it - window.min]
        } ?: range.first

        val cursor = if (text.isEmpty()) afterKeptMark(first, gone) else first

        return besideLink(
            MarkEdit(
                first,
                rangesOf(gone),
                text,
                cursor
            )
        )
    }

    /** A link is on one line: pasted lines go after it or, with more of its text behind them, become spaces. */
    private fun besideLink(edit: MarkEdit): MarkEdit {
        if (StringPatterns.NEW_LINE !in edit.inserted) return edit

        val link = shown.elements.firstOrNull {
            it.isLink && edit.insertAt in it.start + 1 until it.end && !edit.deletes(it.start)
        } ?: return edit

        val hasTextAfter = (edit.insertAt until link.contentEnd).any { !edit.deletes(it) }

        return if (hasTextAfter) {
            edit.copy(inserted = edit.inserted.replace(StringPatterns.NEW_LINE, StringPatterns.SPACE))
        } else {
            edit.copy(insertAt = link.end, cursorAfter = link.end)
        }
    }

    private fun isMark(offset: Int): Boolean =
        shown.isHidden(offset) || shown.lineMarks.any { offset in it.start until it.end }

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

    private fun isGone(element: MarkdownElement, range: IntRange, text: String): Boolean {
        if (element.isUnseen) return isAllAround(element, range)

        val isTypedOver =
            text.isNotEmpty() &&
                StringPatterns.NEW_LINE !in text &&
                !element.isLink &&
                range.first >= element.start &&
                range.last < element.end

        if (isTypedOver) return false
        if (element.contentStart == element.contentEnd) return element.start in range

        return (element.contentStart until element.contentEnd).all {
            it in range || shown.isHidden(it)
        }
    }

    private fun isAllAround(element: MarkdownElement, range: IntRange): Boolean {
        val isAll = range.first <= window.min && range.last >= window.max - 1
        return isAll || (element.start - 1 in range && element.end in range)
    }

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

        val isAfterText = before >= window.min && charAt(offset = before) != StringPatterns.NEW_LINE_CHAR

        val isOnOther = (isAfterText || text.isNotEmpty()) &&
            !text.endsWith(StringPatterns.NEW_LINE)

        return isPast || isOnOther
    }

    private fun join(gone: BooleanArray) {
        shown
            .elements
            .filterNot { gone[it.start - window.min] }
            .sortedBy { it.start }
            .zipWithNext()
            .forEach { (before, after) ->
                val between = before.end until after.start

                val isBroughtTogether =
                    before.kind == after.kind &&
                        before.kind.isFormat &&
                        !between.isEmpty() &&
                        written(range = before.closing) == written(after.opening) &&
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

                last?.last == offset - 1 -> {
                    ranges[ranges.lastIndex] = last.first..offset
                }

                else -> {
                    ranges += offset..offset
                }
            }
        }

        return ranges
    }

    private fun withoutHiddenEnds(start: Int, end: Int): IntRange {
        val seen = (start until end).filter {
            !shown.isHidden(it)
        }

        return if (seen.isEmpty()) start until end else seen.first()..seen.last()
    }

    private fun cursorAt(offset: Int): Int {
        shown.lineMarkAt(offset)?.let {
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
        }?.end ?: offset

    private fun outsideLineMark(offset: Int): Int = shown
        .lineMarks
        .firstOrNull {
            offset in it.start + 1 until it.end
        }?.end ?: offset

    private fun afterOpening(offset: Int): Int {
        val element = shown.elements.firstOrNull {
            offset in it.start + 1 until it.contentStart || offset in it.contentEnd + 1 until it.end
        } ?: return offset

        return if (offset < element.contentStart) element.contentStart else element.end
    }

    private fun afterKeptMark(offset: Int, gone: BooleanArray): Int {
        val mark = shown.lineMarks.firstOrNull { it.start >= offset } ?: return offset

        val isNext = !gone[mark.start - window.min] &&
            (offset until mark.start).all { gone[it - window.min] }

        return if (isNext) mark.end else offset
    }

    private fun charAt(offset: Int): Char? = shown.source.getOrNull(offset - window.min)

    private fun written(range: IntRange): String = shown.source.substring(
        range.first - window.min,
        range.last + 1 - window.min
    )
}
