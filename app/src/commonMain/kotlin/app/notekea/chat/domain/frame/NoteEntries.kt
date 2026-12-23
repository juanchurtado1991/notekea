package app.notekea.chat.domain.frame

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.NoteDocument

/**
 * The entries of a note's text: its list items, tasks and table rows, each with the section it is in. A table's
 * heading row, the one above its rule, names the columns: it is no entry.
 */
internal object NoteEntries {
    /** A [line] as written, trimmed, with the [heading] above it. */
    data class Entry(
        val line: String,
        val heading: String
    ) {
        /** The line as it is shown to the model and offered to the person. */
        val shown: String = line.take(SHOWN)
    }

    fun of(text: String): List<Entry> {
        // The frontmatter's lists are no entries: "tags:" then "- book" in a block.
        val written = NoteDocument.fromText(text).body.lines()

        // A line inside a fenced block of code is neither a heading nor an entry.
        val fences = FenceTracker()
        val fenced = written.map { fences.read(it) }
        val lines = written.map { it.trim() }

        val headings = lines
            .zip(other = fenced)
            .runningFold(initial = "") { heading, (line, isFenced) ->
                val isHeading = !isFenced && LineMarks.of(line).isSectionHeading
                if (isHeading) line else heading
            }.drop(1)

        // A table's header, ruled by the line under it, is no entry: "| Bill | Amount | Due | Paid |" is no bill to
        // mark paid.
        return lines
            .zip(other = headings)
            .filterIndexed { index, (line, _) ->
                val isRuled = isRule(lines.getOrNull(index + 1).orEmpty())

                !fenced[index] &&
                    isEntry(line) &&
                    !isRuled
            }.map { (line, heading) -> Entry(line, heading) }
    }

    // A list item, a task, a numbered item or a table row that writes something: neither the table's rule nor an
    // empty row. A quote's lines, a callout's too, are left as written: the chat changes the note's own lists.
    private fun isEntry(line: String): Boolean {
        val marks = LineMarks.of(line)
        val isRow = marks.isTableRow && line.any { it !in RULE }
        val isItem = marks.isListItem && marks.text.isNotBlank()
        return marks.quoteDepth == 0 && (isRow || isItem)
    }

    // The row under a table's heading row: its cells hold only dashes and colons, a dash at least ("|---|:-:|"),
    // while an empty row ("|  |  |") holds none.
    private fun isRule(line: String): Boolean =
        LineMarks.of(line).isTableRow &&
            line.all { it in RULE } &&
            DASH in line

    private const val RULE = "|-: "
    private const val DASH = '-'
    private const val SHOWN = 140
}
