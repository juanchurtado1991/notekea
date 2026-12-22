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
                MarkdownPatterns.INLINE_CODE
                    .findAll(input = text.substring(start, end))
                    .forEach { ranges += it.range.first + start..it.range.last + start }
            }
        }

        return ranges
    }

    fun withoutCode(text: String): String = rangesOf(text = text)
        .asReversed()
        .fold(text) { left, range -> left.removeRange(range) }
}
