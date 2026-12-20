package app.notekea.shell.data.chat

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownBlocks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.TableRow

/**
 * Text added under a heading the note has goes at the end of that section, its heading not written twice: "## Agenda"
 * goes in a meeting template's own empty Agenda, not below it. The first section of a title wins.
 */
internal object UnderHeadings {
    // CommonMark's: a heading indented four spaces or a tab is code.
    private const val MOST_INDENT = 3
    private val LINE_END = Regex(pattern = "\\r?\\n")

    /**
     * [added] after [before]: each of its top parts headed as a section of [before] at that section's end, the rest
     * by [atEnd] at the note's end, as all of it was before when none is.
     */
    fun placed(before: String, added: String, atEnd: (String, String) -> String): String {
        val parts = partsOf(text = added.trim())
        var text = before
        val left = mutableListOf<String>()

        parts.forEach { part ->
            text = under(before = text, part = part, atEnd = atEnd) ?: text.also { left += part }
        }

        return when {
            left.size == parts.size -> atEnd(before, added)
            left.isEmpty() -> text
            else -> atEnd(text, left.joinToString(separator = "\n\n"))
        }
    }

    // The added text cut at its top headings, each part keeping the headings under it; text before the first is one.
    private fun partsOf(text: String): List<String> {
        val lines = text.lines()
        val levels = levelsOf(lines = lines)
        val top = levels.filter { it > 0 }.minOrNull() ?: return listOf(text)
        val parts = mutableListOf<MutableList<String>>()

        lines.forEachIndexed { index, line ->
            val isTop = levels[index] in 1..top
            if (parts.isEmpty() || isTop) parts += mutableListOf<String>()
            parts.last() += line
        }

        return parts.map { it.joinToString(separator = "\n").trim() }.filter { it.isNotEmpty() }
    }

    // [before] with [part]'s body at the end of the section its heading names; null when it names none of the note's.
    private fun under(before: String, part: String, atEnd: (String, String) -> String): String? {
        val partLines = part.lines()
        val level = levelOf(line = partLines.first()) ?: return null
        val title = titleOf(line = partLines.first())

        val body = partLines
            .drop(n = 1)
            .dropWhile { it.isBlank() }
            .dropLastWhile { it.isBlank() }

        if (body.isEmpty()) return null

        val end = if ("\r\n" in before) "\r\n" else "\n"
        val lines = before.split(end)
        val isCode = codeOf(lines = lines)
        val levels = levelsOf(lines = lines)

        val start = lines.indices.firstOrNull { index ->
            val isHeading = levels[index] == level && levelOf(line = lines[index]) == level
            isHeading && titleOf(line = lines[index]).equals(other = title, ignoreCase = true)
        } ?: return null

        val heading = (start + 1 until lines.size).firstOrNull {
            levels[it] in 1..level
        } ?: lines.size

        val next = titleStartOf(
            lines = lines,
            isCode = isCode,
            levels = levels,
            from = start,
            at = heading
        )

        val section = keptOf(
            lines = lines.subList(fromIndex = 0, toIndex = next),
            levels = levels,
            isCode = isCode
        )

        val sectionText = section.joinToString(separator = end)

        // In the note's own line ending: a section of one line holds none for [atEnd] to take.
        val written = atEnd(sectionText, body.joinToString(separator = "\n"))
            .trimEnd()
            .replace(regex = LINE_END, replacement = end)

        val rest = lines.subList(fromIndex = next, toIndex = lines.size)

        return if (rest.isEmpty()) {
            written + end
        } else {
            written + end + end + rest.joinToString(separator = end)
        }
    }

    // Where the heading at [at] starts: a setext title's words are its paragraph, every line of it up from its last
    // one, after [from] (`a⏎b⏎---` is the title "a b"); a row in a table is none of it, nor indented code where no
    // paragraph goes on above it. An ATX heading is one line. One pass: each run of rows is read once.
    private fun titleStartOf(
        lines: List<String>,
        isCode: List<Boolean>,
        levels: List<Int>,
        from: Int,
        at: Int
    ): Int {
        if (at == lines.size || levelOf(line = lines[at]) != null) return at
        var first = at
        var runStart = -1
        var runRows = emptyList<Boolean>()

        while (first - 1 > from) {
            val index = first - 1
            val line = lines[index]
            val isRow = TableRow.opensRow(text = line.trimStart())

            val isNewRun = isRow && index !in runStart - runRows.size + 1..runStart

            if (isNewRun) {
                runRows = TableRow.tableRowsUp(
                    linesUp = lines.subList(0, index + 1).asReversed().asSequence()
                )

                runStart = index
            }

            val isTableRow = isRow && runRows[runStart - index]

            val isWords =
                !isCode[index] &&
                    levels[index] == 0 &&
                    MarkdownBlocks.isParagraphLine(line = line, isTableRow = isTableRow)

            if (!isWords) break
            first--
        }

        return (first until at).firstOrNull {
            !MarkdownBlocks.isCodeIndented(line = lines[it])
        } ?: at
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

            val isTemplateItem = isEmptyItem(line = line) && !isUnderline
            val isEmpty = !isCode[last - 1] && (line.isBlank() || isTemplateItem)
            if (!isEmpty) break
            last--
        }

        return lines.subList(fromIndex = 0, toIndex = last)
    }

    // Each line's heading level, 0 when it is none: an ATX heading or a setext heading's text, never in code.
    private fun levelsOf(lines: List<String>): List<Int> {
        val isCode = codeOf(lines = lines)

        return lines.indices.map { index ->
            if (isCode[index]) {
                0
            } else {
                levelOf(line = lines[index]) ?: setextOf(lines, isCode, index) ?: 0
            }
        }
    }

    // The level of the setext heading whose text is the line at [index], under it its = or - line. The table walk
    // runs only over an underline, so a long table is read once, not once per row.
    private fun setextOf(lines: List<String>, isCode: List<Boolean>, index: Int): Int? {
        val under = lines.getOrNull(index = index + 1) ?: return null
        val level = MarkdownBlocks.setextLevelOf(line = under)
        if (level == 0 || isCode[index + 1]) return null

        val linesUp = lines
            .subList(
                fromIndex = 0,
                toIndex = index + 1
            )
            .asReversed()
            .asSequence()

        // A line of tags over a rule ("#recipe\n---") is no heading: notes write their tags so. Nor is indented code
        // or a list's lazy line.
        val isText = MarkdownBlocks.isSetextText(
            line = lines[index],
            isTableRow = TableRow.isInTable(linesUp = linesUp),
            isTagLineText = false
        )

        return level.takeIf {
            isText && MarkdownBlocks.isOwnParagraph(linesUp = linesUp)
        }
    }

    // Whether each line is in code.
    private fun codeOf(lines: List<String>): List<Boolean> {
        val fences = FenceTracker()
        return lines.map { fences.read(text = it) }
    }

    // An ATX heading's level; closing #s only after a space, so "## C#" is not "## C".
    private fun levelOf(line: String): Int? = headingOf(line = line)?.headingLevel

    private fun titleOf(line: String): String? = headingOf(line = line)?.headingTitle

    private fun headingOf(line: String): LineMarks? = LineMarks.of(line = line).takeIf {
        it.isSectionHeading &&
            it.indent.length <= MOST_INDENT &&
            StringPatterns.TAB_CHAR !in it.indent &&
            it.headingTitle.isNotEmpty()
    }

    // An empty list item a template leaves under a heading for what is written there: "-", "- [ ]".
    private fun isEmptyItem(line: String): Boolean {
        val marks = LineMarks.of(line = line)

        return marks.isListItem &&
            !marks.isNumbered &&
            marks.text.isBlank() &&
            (marks.taskState == null || marks.taskState == MarkdownSyntax.TASK_OPEN_STATE)
    }
}
