package app.notekea.core.notes.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * Headings in text order: one to six `#` and a space, outside fenced code. Text as a reader sees it; closing `#`s
 * dropped; empty headings left out.
 */
class OutlineFinder {
    private val stripper = MarkdownLineStripper()

    fun headings(text: String): List<OutlineHeading> {
        val headings = mutableListOf<OutlineHeading>()
        val openLevels = ArrayDeque<Int>()
        val fences = FenceTracker()
        var lineStart = 0

        while (lineStart <= text.length) {
            val newline = text.indexOf(StringPatterns.NEW_LINE_CHAR, lineStart)

            val lineEnd = if (newline < 0) text.length else newline

            val line = text
                .substring(
                    startIndex = lineStart,
                    endIndex = lineEnd
                ).removeSuffix(CARRIAGE_RETURN)

            if (!fences.read(line)) {
                headingOf(
                    line,
                    lineStart,
                    openLevels
                )?.let { headings += it }
            }

            if (newline < 0) break
            lineStart = newline + 1
        }

        return headings
    }

    /** One step deeper than the lower levels still open above it; null for a non-heading line. */
    private fun headingOf(line: String, offset: Int, openLevels: ArrayDeque<Int>): OutlineHeading? {
        val match = MarkdownSyntax.HEADING.matchEntire(line) ?: return null
        val marks = match.groupValues[1]

        val content = LineMarks.withoutClosingMarks(match.groupValues[2])

        val shown = stripper
            .strip(
                marks + StringPatterns.SPACE + content,
                emptyList()
            ).text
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
