package app.notekea.chat.domain.writing

import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.core.domain.LineEnds
import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownBlocks
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * Text added under a heading the note has goes at the end of that section, without writing the heading twice. The first
 * section of a title wins. An item or a row joins the list or the table right under the heading, before the headings
 * under it.
 */
internal object UnderHeadings {
    // CommonMark's: a heading indented four spaces or a tab is code.
    private const val MOST_INDENT = 3

    /**
     * [added] after [before]: each top part whose heading [before] has goes at that section's end, the rest by [atEnd]
     * at the note's end.
     */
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

    // The added text cut at its top headings, each part keeping the headings under it; text before the first is one.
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

    // [before] with [part]'s body at the end of the section its heading names; null when it names none of the note's.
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

        // In the note's own line ending: a section of one line holds none for [atEnd] to take.
        val written = LineEnds.withEnds(atEnd(sectionText, body.joinToString("\n")).trimEnd(), end)

        val rest = lines.subList(next, lines.size)

        return if (rest.isEmpty()) {
            written + end
        } else {
            written + end + end + rest.joinToString(end)
        }
    }

    // The section without the blank lines and empty template items at its end; a setext underline and code kept.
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

    // Each line's heading level, 0 when it is none: an ATX heading or a setext heading's text, never in code.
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

    // The level of the setext heading whose text is the line at [index], under it its = or - line.
    private fun setextOf(lines: List<String>, isCode: List<Boolean>, index: Int): Int? {
        val line = lines[index]
        val under = lines.getOrNull(index + 1) ?: return null

        // A line of tags over a rule ("#recipe\n---") is no heading: notes write their tags so.
        val isText = MarkdownBlocks.isSetextText(line, false) && !isCode[index + 1]

        if (!isText) return null
        return MarkdownBlocks.setextLevelOf(line = under).takeIf { it > 0 }
    }

    // An ATX heading's level; closing #s only after a space, so "## C#" is not "## C".
    private fun levelOf(line: String): Int? = headingOf(line)?.headingLevel

    private fun titleOf(line: String): String? = headingOf(line)?.headingTitle

    private fun headingOf(line: String): LineMarks? = LineMarks.of(line = line).takeIf {
        it.isSectionHeading &&
            it.indent.length <= MOST_INDENT &&
            StringPatterns.TAB_CHAR !in it.indent &&
            it.headingTitle.isNotEmpty()
    }

    // An empty list item a template leaves under a heading for what is written there: "-", "- [ ]".
    private fun isEmptyItem(line: String): Boolean {
        val marks = LineMarks.of(line)

        return marks.isListItem &&
            !marks.isNumbered &&
            marks.text.isBlank() &&
            (marks.taskState == null || marks.taskState == MarkdownSyntax.TASK_OPEN_STATE)
    }
}
