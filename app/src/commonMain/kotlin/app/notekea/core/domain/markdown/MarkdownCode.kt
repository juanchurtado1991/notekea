package app.notekea.core.domain.markdown

import app.notekea.core.domain.forEachLine

/**
 * Where a text's code stands, its fenced blocks ([FenceTracker], one left open running to the end, as a stopped answer
 * leaves it) and its inline code ([MarkdownPatterns.INLINE_CODE]): what the text quotes, never its own words.
 */
object MarkdownCode {
    /** The ranges of [text]'s code, in order. */
    fun rangesOf(text: String): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        val fences = FenceTracker()

        text.forEachLine { start, end ->
            val isFenced = fences.read(text = text, start = start, end = end)

            if (isFenced) {
                ranges += start until end
            } else {
                MarkdownPatterns.INLINE_CODE
                    .findAll(input = text.substring(startIndex = start, endIndex = end))
                    .forEach { ranges += it.range.first + start..it.range.last + start }
            }
        }

        return ranges
    }

    /** [text] without its code. */
    fun withoutCode(text: String): String = rangesOf(text = text)
        .asReversed()
        .fold(initial = text) { left, range -> left.removeRange(range = range) }
}
