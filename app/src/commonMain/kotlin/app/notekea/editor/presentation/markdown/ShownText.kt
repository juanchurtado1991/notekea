package app.notekea.editor.presentation.markdown

import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.markdown.CalloutParser
import app.notekea.core.domain.markdown.ListGlyphs

/**
 * What the text field shows of the note's [window], whose text is [source]: [text], without the marks [hidden] and with
 * a glyph for some of them ([glyphs]: a list's dot), styled by [spans], in its own offsets. [elements] and [lineMarks]
 * say which marks belong together. [toShown] and [toNote] turn offsets.
 */
class ShownText(
    val source: String,
    val window: TextRange,
    val hidden: List<IntRange> = emptyList(),
    val glyphs: List<IndexedValue<Char>> = emptyList(),
    val elements: List<MarkdownElement> = emptyList(),
    val lineMarks: List<LineMark> = emptyList(),
    styled: List<HighlightSpan> = emptyList()
) {
    val text: String = StringBuilder(source).also { shown ->
        glyphs.forEach { shown[it.index - window.min] = it.value }

        hidden.asReversed().forEach {
            shown.deleteRange(
                startIndex = it.first - window.min,
                endIndex = it.last + 1 - window.min
            )
        }
    }.toString()

    val spans: List<HighlightSpan> = styled.mapNotNull { span ->
        val start = toShown(offset = window.min + span.start)
        val end = toShown(offset = window.min + span.end)

        if (end > start) {
            span.copy(start = start, end = end)
        } else {
            null
        }
    }

    /** Where the note's [offset] is in the shown text: a hidden mark's characters are all where the mark was. */
    fun toShown(offset: Int): Int {
        val inWindow = offset.coerceIn(minimumValue = window.min, maximumValue = window.max)
        var removed = 0

        for (range in hidden) {
            if (range.first >= inWindow) break
            removed += minOf(range.last + 1, inWindow) - range.first
        }

        return inWindow - window.min - removed
    }

    /** Where the shown text's [offset] is in the note: after the marks hidden there, so before a line's text. */
    fun toNote(offset: Int): Int {
        var inNote = window.min + offset.coerceIn(minimumValue = 0, maximumValue = text.length)

        for (range in hidden) {
            if (range.first > inNote) break
            inNote += range.last + 1 - range.first
        }

        return inNote
    }

    fun isHidden(offset: Int): Boolean = hidden.any {
        offset in it
    }

    /** The marks of the line whose opening holds the note's [offset], up to where its text starts. */
    fun lineMarkAt(offset: Int): LineMark? = lineMarks.firstOrNull {
        offset in it.start..it.end
    }

    /** The link, or the file that is not a picture, whose character is at the shown text's [index]; null elsewhere. */
    fun linkAt(index: Int): MarkdownElement? {
        if (index !in text.indices) return null
        val inNote = toNote(offset = index)

        return elements.firstOrNull {
            it.isLink &&
                (!it.isEmbed || it.isFile) &&
                inNote in it.contentStart until it.contentEnd
        }
    }

    /** The quotes of the text, each a run of lines with the mark; what else is in them is not looked at. */
    val quotes: List<ShownQuote> by lazy {
        val found = mutableListOf<ShownQuote>()

        lineMarks.filter { it.quoteEnd > it.start }.forEach { mark ->
            val end = window.min + source.lineEndAt(index = mark.end - window.min)
            val before = found.lastOrNull()

            if (before?.end == mark.start - 1) {
                found[found.lastIndex] = before.copy(end = end)
            } else {
                found += quoteAt(mark = mark, end = end)
            }
        }

        found
    }

    /** The quote that is all the text, but for the blank lines after it: it is drawn with its margins. */
    val wholeQuote: ShownQuote?
        get() = quotes.singleOrNull()?.takeIf {
            it.start == window.min && source.substring(startIndex = it.end - window.min).isBlank()
        }

    private fun quoteAt(mark: LineMark, end: Int): ShownQuote {
        val line = source.substring(
            startIndex = mark.quoteEnd - window.min,
            endIndex = end - window.min
        )

        return ShownQuote(
            start = mark.start,
            end = end,
            header = mark.callout?.let { CalloutParser().header(line = line) },
            iconAt = mark.quoteEnd,
            isTitled = end > mark.end
        )
    }

    /** The note's characters of [element], its marks included. */
    fun written(element: MarkdownElement): String = source.substring(
        startIndex = element.start - window.min,
        endIndex = element.end - window.min
    )

    companion object {
        /** Room for a callout's icon, before its title. */
        const val ICON_ROOM = ListGlyphs.ICON_ROOM
    }
}
