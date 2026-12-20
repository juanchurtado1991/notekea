package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.InlineMarks
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * One short line added to a note that ends in a list is written as its next item, the page it is from linked in it,
 * not as a paragraph of its own under the list.
 */
internal object ListedLine {
    private const val WEB = "http"

    // Words, bold or not, a link or a quoted title: never a heading, a table's row, a picture, a tag nor a callout.
    private const val QUOTES = "\"“«¿¡"

    private val ENDED = Regex(pattern = "(\\d{4}-\\d{2}-\\d{2}|\\^[\\w-]+)$")

    private const val ITEMS = 2
    private const val MOST = 160

    /** [text] as it goes at the end of [body]: an item when [body] ends in a list of them, else as it is. */
    fun of(text: String, body: String): String = boxedOf(
        text = text,
        body = body
    ) ?: itemOf(text = text, body = body)

    // Bullets under a list of links with boxes take its open box, as books added under "- [ ] [[Dune]]" are no plain
    // bullets. Null when [text] or [body] is anything else.
    private fun boxedOf(text: String, body: String): String? {
        val lines = text.trim().lines()

        val last = body
            .lines()
            .filter { it.isNotBlank() }
            .takeLast(n = ITEMS)

        // A sentence is a remark, never one more thing of the list: "- Ana recommended it." is no task.
        val isBullets = lines.all {
            val marks = outerItemOf(line = it)

            marks != null &&
                !marks.isNumbered &&
                !marks.isTask &&
                it.length <= MOST &&
                !it.trimEnd().endsWith(char = '.')
        }

        val isBoxes = last.size == ITEMS && last.all {
            val marks = outerItemOf(line = it)

            marks != null &&
                !marks.isNumbered &&
                marks.isTask &&
                marks.text.startsWith(prefix = "[")
        }

        if (!isBullets || !isBoxes) return null

        return lines.joinToString(separator = "\n") {
            marksAfter(item = last.last()) + LineMarks.of(line = it).text.trim()
        }
    }

    // [line] as an item at its start, of the list a note ends in, with words of its own; null for any other line.
    private fun outerItemOf(line: String): LineMarks? = LineMarks.of(line = line).takeIf {
        it.isListItem &&
            it.blockStart == 0 &&
            it.text.isNotBlank()
    }

    // An address of the web as a link of its own: "[Hotel Baixa](https://…)".
    private fun isWebLink(line: String): Boolean {
        val link = MarkdownPatterns.MARKDOWN_LINK.matchEntire(input = line) ?: return false

        return link.groupValues[MarkdownPatterns.EMBED_GROUP].isEmpty() &&
            link.groupValues[MarkdownPatterns.TEXT_GROUP].isNotEmpty() &&
            link.groupValues[MarkdownPatterns.MARKDOWN_TARGET_GROUP].startsWith(prefix = WEB)
    }

    private fun itemOf(text: String, body: String): String {
        val lines = text.lines().filter { it.isNotBlank() }
        val line = lines.firstOrNull()?.trim().orEmpty()
        val link = lines.getOrNull(index = 1)?.trim()

        val isOne = lines.size == 1 || (
            lines.size == 2 &&
                link != null &&
                isWebLink(line = link)
            )

        val last = body
            .lines()
            .filter { it.isNotBlank() }
            .takeLast(n = ITEMS)

        val isList = last.size == ITEMS && last.all { outerItemOf(line = it) != null }

        val isItem = outerItemOf(line = line) != null

        val isShort =
            line.length <= MOST && (isItem || InlineMarks.isWords(line = line, openers = QUOTES))

        if (!isOne ||
            !isList ||
            !isShort
        ) {
            return text
        }

        // A sentence that ends as none of the list's items does is a paragraph of its own.
        val isSentence = line.endsWith(char = '.') && !last.last().trimEnd().endsWith(char = '.')
        if (isSentence && !isItem) return text

        // After a task's date or a block's id the link would cut it off.
        if (link != null && ENDED.containsMatchIn(input = line)) return text

        val marks = if (isItem) "" else marksAfter(item = last.last())
        val cited = if (link == null) "" else " ($link)"
        return marks + line + cited
    }

    // The marks of the item after [item]: the next number, and an open box only in a list of links ("- [x] [[Dune]]"):
    // "the hotel is Hotel Baixa" under two tasks is no task of its own.
    private fun marksAfter(item: String): String {
        val marks = LineMarks.of(line = item)
        val isLinked = marks.text.startsWith(prefix = "[")
        val marker = marks.marker

        val next = if (marks.isNumbered) {
            nextOf(number = marker.dropLast(n = 1)) + marker.last()
        } else {
            marker
        }

        val box = if (marks.isTask && isLinked) MarkdownSyntax.TASK_BOX else ""
        val start = marks.blockStart

        val gap = item.substring(
            startIndex = start + marker.length,
            endIndex = marks.boxStart
        )

        return item.substring(startIndex = 0, endIndex = start) + next + gap + box
    }

    // The number after [number], counted on its digits: one of ten digits or more is no Int.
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
