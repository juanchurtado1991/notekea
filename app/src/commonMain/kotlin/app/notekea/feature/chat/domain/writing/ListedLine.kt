package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.InlineMarks
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.common.time.CalendarDate

internal object ListedLine {
    private const val WEB = "http"

    private const val QUOTES = "\"“«¿¡"

    private val ENDED = Regex("(${CalendarDate.ISO_PATTERN}|\\^[\\w-]+)$")

    private const val ITEMS = 2
    private const val MOST = 160

    fun of(text: String, body: String): String = boxedOf(text, body) ?: itemOf(text, body)

    private fun boxedOf(text: String, body: String): String? {
        val lines = text.trim().lines()

        val last = endOf(body)

        val isBullets = lines.all {
            val marks = outerItemOf(it)

            marks != null &&
                !marks.isNumbered &&
                !marks.isTask &&
                it.length <= MOST &&
                !it.trimEnd().endsWith('.')
        }

        val isBoxes = last.size == ITEMS && last.all {
            val marks = outerItemOf(it)

            marks != null &&
                !marks.isNumbered &&
                marks.isTask &&
                marks.text.startsWith("[")
        }

        if (!isBullets || !isBoxes) return null

        return lines.joinToString("\n") {
            marksAfter(item = last.last()) + LineMarks.of(it).text.trim()
        }
    }

    private fun endOf(body: String): List<String> = body
        .lines()
        .filter { it.isNotBlank() }
        .takeLast(ITEMS)

    private fun outerItemOf(line: String): LineMarks? = LineMarks.of(line = line).takeIf {
        it.isListItem &&
            it.blockStart == 0 &&
            it.text.isNotBlank()
    }

    private fun isWebLink(line: String): Boolean {
        val link = MarkdownPatterns.MARKDOWN_LINK.matchEntire(line) ?: return false

        return link.groupValues[MarkdownPatterns.EMBED_GROUP].isEmpty() &&
            link.groupValues[MarkdownPatterns.TEXT_GROUP].isNotEmpty() &&
            link.groupValues[MarkdownPatterns.MARKDOWN_TARGET_GROUP].startsWith(WEB)
    }

    private fun itemOf(text: String, body: String): String {
        val lines = text.lines().filter { it.isNotBlank() }
        val line = lines.firstOrNull()?.trim().orEmpty()
        val link = lines.getOrNull(1)?.trim()

        val isOne = lines.size == 1 || (
            lines.size == 2 &&
                link != null &&
                isWebLink(link)
        )

        val last = endOf(body)
        val isList = last.size == ITEMS && last.all { outerItemOf(line = it) != null }

        val isItem = outerItemOf(line = line) != null

        val isShort = line.length <= MOST && (isItem || InlineMarks.isWords(line, QUOTES))

        if (!isOne ||
            !isList ||
            !isShort
        ) {
            return text
        }

        val isSentence = line.endsWith('.') && !last.last().trimEnd().endsWith('.')
        if (isSentence && !isItem) return text

        // A link after a task's date or a block id would cut it off.
        if (link != null && ENDED.containsMatchIn(line)) return text

        val marks = if (isItem) "" else marksAfter(last.last())
        val cited = if (link == null) "" else " ($link)"
        return marks + line + cited
    }

    private fun marksAfter(item: String): String {
        val marks = LineMarks.of(item)
        val isLinked = marks.text.startsWith("[")
        val marker = marks.marker

        val next = if (marks.isNumbered) {
            nextOf(number = marker.dropLast(1)) + marker.last()
        } else {
            marker
        }

        val box = if (marks.isTask && isLinked) MarkdownSyntax.TASK_BOX else ""
        val start = marks.blockStart

        val gap = item.substring(start + marker.length, marks.boxStart)

        return item.substring(startIndex = 0, endIndex = start) + next + gap + box
    }

    // Counted on its digits: a number of ten or more digits is no Int.
    private fun nextOf(number: String): String {
        val digits = number.toCharArray()
        val nines = digits.takeLastWhile { it == '9' }.size
        val at = digits.size - nines - 1
        for (index in at + 1..digits.lastIndex) digits[index] = '0'
        if (at < 0) return "1" + digits.concatToString()
        digits[at] = digits[at] + 1
        return digits.concatToString()
    }
}
