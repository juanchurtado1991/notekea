package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.TableRow

/** What is whole of a text cut anywhere: up to the end of its last sentence, line or row of a table. */
internal object WholeText {
    fun of(cut: String): String {
        val text = cut.trimEnd()
        val lines = text.substringBeforeLast('\n', "")
        val last = text.substringAfterLast('\n')

        // A point after a digit may be in the middle of a figure.
        val ended = if (OPEN_FIGURE.containsMatchIn(last)) last else "$last\n"

        // The number of an item ends as a sentence does.
        val whole = GoneLines.SENTENCE_END
            .findAll(ended)
            .lastOrNull()
            ?.let { last.take(it.range.first) }
            ?.takeIf { said -> !TableRow.isCut(last) && said.any { it.isLetter() } }

        val kept = whole ?: last.takeUnless { saysAny(lines.lines() + last) }
        return listOfNotNull(lines.ifEmpty { null }, kept).joinToString("\n").trimEnd()
    }

    /** Whether something is said before the last of [lines] that is no heading, nor the head of a table. */
    private fun saysAny(lines: List<String>): Boolean = lines.zipWithNext().any { (line, next) ->
        line.isNotBlank() && !LineMarks.of(line).isHeading && !isRule(line) && !isRule(next)
    }

    private fun isRule(line: String): Boolean = TableRow.isDelimiterRow(line, false)

    private val OPEN_FIGURE = Regex("\\d\\.$")
}
