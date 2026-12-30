package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.LineEnds
import app.notekea.core.common.StringPatterns
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownBlocks
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.feature.chat.domain.frame.NoteEntries

/** The first section of a title wins. */
internal object UnderHeadings {
    private const val MOST_INDENT = 3

    fun placed(before: String, added: String, atEnd: (String, String) -> String): String {
        val parts = partsOf(added.trim())
        var text = before
        val left = mutableListOf<String>()

        parts.forEach { part ->
            text = under(text, part, atEnd) ?: text.also { left += part }
        }

        return when {
            left.size == parts.size -> atEnd(before, added)
            left.isEmpty() -> text
            else -> atEnd(text, left.joinToString("\n\n"))
        }
    }

    private fun partsOf(text: String): List<String> {
        val lines = text.lines()
        val levels = levelsOf(lines)
        val top = levels.filter { it > 0 }.minOrNull() ?: return listOf(text)
        val parts = mutableListOf<MutableList<String>>()

        lines.forEachIndexed { index, line ->
            val isTop = levels[index] in 1..top
            if (parts.isEmpty() || isTop) parts += mutableListOf<String>()
            parts.last() += line
        }

        return parts.map { it.joinToString("\n").trim() }.filter { it.isNotEmpty() }
    }

    private fun under(before: String, part: String, atEnd: (String, String) -> String): String? {
        val partLines = part.lines()
        val level = levelOf(partLines.first()) ?: return null
        val title = titleOf(partLines.first())

        val body = partLines
            .drop(n = 1)
            .dropWhile { it.isBlank() }
            .dropLastWhile { it.isBlank() }

        if (body.isEmpty()) return null

        val end = LineEnds.of(before)
        val lines = before.split(end)
        val isCode = NoteEntries.fencedIn(lines)
        val levels = levelsOf(lines)

        val start = lines.indices.firstOrNull { index ->
            val isHeading = levels[index] == level && levelOf(line = lines[index]) == level
            isHeading && titleOf(line = lines[index]).equals(title, true)
        } ?: return null

        val headings = (start + 1 until lines.size).filter { levels[it] > 0 }
        val own = (start + 1 until (headings.firstOrNull() ?: lines.size)).filterNot { isCode[it] }.map { lines[it] }
        val isJoining = ListPlaces.isJoining(part) && ListPlaces.isHeldBy(own, part)
        val next = headings.firstOrNull { isJoining || levels[it] <= level } ?: lines.size

        val section = keptOf(
            lines.subList(0, next),
            levels,
            isCode
        )

        val sectionText = section.joinToString(end)

        val written = LineEnds.withEnds(atEnd(sectionText, body.joinToString("\n")).trimEnd(), end)

        val rest = lines.subList(next, lines.size)

        return if (rest.isEmpty()) {
            written + end
        } else {
            written + end + end + rest.joinToString(end)
        }
    }

    private fun keptOf(
        lines: List<String>,
        levels: List<Int>,
        isCode: List<Boolean>
    ): List<String> {
        var last = lines.size

        while (last > 0) {
            val line = lines[last - 1]

            val isUnderline =
                last >= 2 &&
                    levels[last - 2] > 0 &&
                    levelOf(line = lines[last - 2]) == null

            val isTemplateItem = isEmptyItem(line) && !isUnderline
            val isEmpty = !isCode[last - 1] && (line.isBlank() || isTemplateItem)
            if (!isEmpty) break
            last--
        }

        return lines.subList(0, last)
    }

    private fun levelsOf(lines: List<String>): List<Int> {
        val isCode = NoteEntries.fencedIn(lines)

        return lines.indices.map { index ->
            if (isCode[index]) {
                0
            } else {
                levelOf(lines[index]) ?: setextOf(lines, isCode, index) ?: 0
            }
        }
    }

    private fun setextOf(lines: List<String>, isCode: List<Boolean>, index: Int): Int? {
        val line = lines[index]
        val under = lines.getOrNull(index + 1) ?: return null

        // Tags over a rule ("#recipe\n---") are no setext heading.
        val isText = MarkdownBlocks.isSetextText(line, false) && !isCode[index + 1]

        if (!isText) return null
        return MarkdownBlocks.setextLevelOf(line = under).takeIf { it > 0 }
    }

    // Closing #s count only after a space, so "## C#" is not "## C".
    private fun levelOf(line: String): Int? = headingOf(line)?.headingLevel

    private fun titleOf(line: String): String? = headingOf(line)?.headingTitle

    private fun headingOf(line: String): LineMarks? = LineMarks.of(line = line).takeIf {
        it.isSectionHeading &&
            it.indent.length <= MOST_INDENT &&
            StringPatterns.TAB_CHAR !in it.indent &&
            it.headingTitle.isNotEmpty()
    }

    private fun isEmptyItem(line: String): Boolean {
        val marks = LineMarks.of(line)

        return marks.isListItem &&
            !marks.isNumbered &&
            marks.text.isBlank() &&
            (marks.taskState == null || marks.taskState == MarkdownSyntax.TASK_OPEN_STATE)
    }
}
