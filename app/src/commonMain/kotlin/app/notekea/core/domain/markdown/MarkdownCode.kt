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

    /**
     * Which lines of [text] are code: those of a fenced block, and those four spaces past where the text of their list
     * item, or the line, starts, unless they go on a paragraph.
     */
    fun linesOf(text: String): Set<Int> {
        val fences = FenceTracker()
        var isInParagraph = false

        return text
            .split('\n')
            .withIndex()
            .filter { (_, line) ->
                val isIndented = line.isNotBlank() && indentOf(line) >= fences.listContent + CODE_INDENT
                val isCode = (isIndented && !isInParagraph && !fences.isOpen) || fences.read(line)

                val isApart =
                    isCode || LineMarks.of(line).isSectionHeading || MarkdownBlocks.isRule(line)
                isInParagraph = line.isNotBlank() && !isApart
                isCode
            }.mapTo(HashSet()) { it.index }
    }

    // A tab goes on to the next place a multiple of four is at.
    private fun indentOf(line: String): Int = line
        .takeWhile { it.isWhitespace() }
        .fold(0) { width, char -> if (char == '\t') width + CODE_INDENT - width % CODE_INDENT else width + 1 }

    private const val CODE_INDENT = 4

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
