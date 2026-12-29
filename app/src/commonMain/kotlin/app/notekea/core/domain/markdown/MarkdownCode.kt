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

    /** Which lines of [text] are code: those of a fenced block, and those four spaces in, under no text or list item. */
    fun linesOf(text: String): Set<Int> {
        val fences = FenceTracker()
        var isUnderText = false
        var isInItem = false

        return text
            .split('\n')
            .withIndex()
            .filter { (_, line) ->
                val isFenced = fences.read(line)
                val isIndented = INDENTED.containsMatchIn(line)

                if (!isIndented) {
                    isUnderText = line.isNotBlank()
                    if (isUnderText) isInItem = LineMarks.of(line).isListItem
                }

                isFenced || (isIndented && !isUnderText && !isInItem)
            }.mapTo(HashSet()) { it.index }
    }

    private val INDENTED = Regex("^(?: {4}| {0,3}\\t)\\s*\\S")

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
}
