package app.notekea.core.domain.markdown

import app.notekea.core.domain.forEachLine

/** Where a text's code stands: fenced blocks (one left open runs to the end) and inline code. */
object MarkdownCode {
    fun rangesOf(text: String): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        val fences = FenceTracker()

        text.forEachLine { start, end ->
            val isFenced = fences.read(text, start, end)

            if (isFenced) {
                ranges += start until end
            } else {
                inlineRangesOf(text.substring(start, end)).forEach { ranges += it.first + start..it.last + start }
            }
        }

        return ranges
    }

    /** The inline code of one [line], by its place in it. */
    fun inlineRangesOf(line: String): List<IntRange> = MarkdownPatterns.INLINE_CODE
        .findAll(input = line)
        .map { it.range }
        .toList()

    /** Whether one of [ranges] holds the whole of [range]. */
    fun isWithin(range: IntRange, ranges: List<IntRange>): Boolean = ranges.any {
        it.first <= range.first && range.last <= it.last
    }

    /** The lines of [text] in no fenced block, as written. */
    fun linesOutsideFences(text: String): List<String> {
        val fences = FenceTracker()
        return text.lines().filterNot { fences.read(it) }
    }

    fun withoutCode(text: String): String = rangesOf(text = text)
        .asReversed()
        .fold(text) { left, range -> left.removeRange(range) }
}
