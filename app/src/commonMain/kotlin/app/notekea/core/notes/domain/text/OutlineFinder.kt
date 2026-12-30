package app.notekea.core.notes.domain.text

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.forEachLine
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownSyntax

class OutlineFinder {
    private val stripper = MarkdownLineStripper()

    fun headings(text: String): List<OutlineHeading> {
        val headings = mutableListOf<OutlineHeading>()
        val openLevels = ArrayDeque<Int>()
        val fences = FenceTracker()

        text.forEachLine { lineStart, lineEnd ->
            val line = text
                .substring(startIndex = lineStart, endIndex = lineEnd)
                .removeSuffix(CARRIAGE_RETURN)

            if (!fences.read(line)) {
                headingOf(
                    line,
                    lineStart,
                    openLevels
                )?.let { headings += it }
            }
        }

        return headings
    }

    private fun headingOf(line: String, offset: Int, openLevels: ArrayDeque<Int>): OutlineHeading? {
        val match = MarkdownSyntax.HEADING.matchEntire(line) ?: return null
        val marks = match.groupValues[1]

        val content = LineMarks.withoutClosingMarks(match.groupValues[2])

        val shown = stripper
            .strip(marks + StringPatterns.SPACE + content, emptyList())
            .text
            .trim()

        if (shown.isEmpty()) return null
        val level = marks.length
        while (openLevels.lastOrNull()?.let { it >= level } == true) openLevels.removeLast()

        val heading = OutlineHeading(
            level,
            shown,
            offset,
            openLevels.size
        )

        openLevels.addLast(level)

        return heading
    }

    companion object {
        private const val CARRIAGE_RETURN = "\r"
    }
}
