package app.notekea.feature.editor.presentation.markdown

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.lineEndAt
import app.notekea.core.common.markdown.CalloutParser

class ShownText(
    val source: String,
    val window: TextRange,
    val hidden: List<IntRange> = emptyList(),
    val glyphs: List<IndexedValue<Char>> = emptyList(),
    val elements: List<MarkdownElement> = emptyList(),
    val lineMarks: List<LineMark> = emptyList(),
    styled: List<HighlightSpan> = emptyList()
) {
    val text: String = StringBuilder(source)
        .also { shown ->
            glyphs.forEach { shown[it.index - window.min] = it.value }

            hidden.asReversed().forEach {
                shown.deleteRange(it.first - window.min, it.last + 1 - window.min)
            }
        }.toString()

    val spans: List<HighlightSpan> = styled.mapNotNull { span ->
        val start = toShown(window.min + span.start)
        val end = toShown(window.min + span.end)

        if (end > start) {
            span.copy(start = start, end = end)
        } else {
            null
        }
    }

    fun toShown(offset: Int): Int {
        val inWindow = offset.coerceIn(window.min, window.max)
        var removed = 0

        for (range in hidden) {
            if (range.first >= inWindow) break
            removed += minOf(range.last + 1, inWindow) - range.first
        }

        return inWindow - window.min - removed
    }

    fun toNote(offset: Int): Int {
        var inNote = window.min + offset.coerceIn(0, text.length)

        for (range in hidden) {
            if (range.first > inNote) break
            inNote += range.last + 1 - range.first
        }

        return inNote
    }

    fun isHidden(offset: Int): Boolean = hidden.any {
        offset in it
    }

    fun lineMarkAt(offset: Int): LineMark? = lineMarks.firstOrNull {
        offset in it.start..it.end
    }

    fun linkAt(index: Int): MarkdownElement? {
        if (index !in text.indices) return null
        val inNote = toNote(index)

        return elements.firstOrNull {
            it.isLink &&
                (!it.isEmbed || it.isFile) &&
                inNote in it.contentStart until it.contentEnd
        }
    }

    val quotes: List<ShownQuote> by lazy {
        val found = mutableListOf<ShownQuote>()

        lineMarks.filter { it.quoteEnd > it.start }.forEach { mark ->
            val end = window.min + source.lineEndAt(mark.end - window.min)
            val before = found.lastOrNull()

            if (before?.end == mark.start - 1) {
                found[found.lastIndex] = before.copy(end = end)
            } else {
                found += quoteAt(mark, end)
            }
        }

        found
    }

    val wholeQuote: ShownQuote?
        get() = quotes.singleOrNull()?.takeIf {
            it.start == window.min && source.substring(it.end - window.min).isBlank()
        }

    private fun quoteAt(mark: LineMark, end: Int): ShownQuote {
        val line = source.substring(mark.quoteEnd - window.min, end - window.min)

        return ShownQuote(
            mark.start,
            end,
            mark.callout?.let { CalloutParser().header(line) },
            mark.quoteEnd,
            end > mark.end
        )
    }

    fun written(element: MarkdownElement): String = source.substring(
        element.start - window.min,
        element.end - window.min
    )
}
