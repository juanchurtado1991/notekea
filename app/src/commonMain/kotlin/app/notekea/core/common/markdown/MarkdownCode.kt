package app.notekea.core.common.markdown

import app.notekea.core.common.forEachLine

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

    private fun indentOf(line: String): Int = line
        .takeWhile { it.isWhitespace() }
        .fold(0) { width, char -> if (char == '\t') width + CODE_INDENT - width % CODE_INDENT else width + 1 }

    private const val CODE_INDENT = 4

    fun inlineRangesOf(line: String): List<IntRange> = MarkdownPatterns.INLINE_CODE
        .findAll(input = line)
        .map { it.range }
        .toList()

    fun isWithin(range: IntRange, ranges: List<IntRange>): Boolean = ranges.any {
        it.first <= range.first && range.last <= it.last
    }

    fun linesOutsideFences(text: String): List<String> {
        val fences = FenceTracker()
        return text.lines().filterNot { fences.read(it) }
    }
}
