package app.notekea.chat.domain.frame

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.NoteDocument

/**
 * The entries of a note's text: its list items, tasks and table rows, each with the section it is in. A table's
 * heading row, the one above its rule, names the columns: it is no entry.
 */
internal object NoteEntries {
    /** A [line] as written, trimmed, with its [kind] and its section: the [heading] above it and which one it is. */
    data class Entry(
        val line: String,
        val kind: NoteEntryKind,
        val heading: String,
        val section: Int
    ) {
        /** The line as it is shown to the model and offered to the person. */
        val shown: String = line.take(n = SHOWN)
    }

    fun of(text: String): List<Entry> {
        // The frontmatter's lists are no entries: "tags:" then "- book" in a block.
        val written = NoteDocument.fromText(text = text).body.lines()

        // A line inside a fenced block of code is neither a heading nor an entry.
        val fences = FenceTracker()
        val fenced = written.map { fences.read(text = it) }
        val lines = written.map { it.trim() }

        val sections = lines
            .zip(other = fenced)
            .runningFold(initial = Section()) { section, (line, isFenced) ->
                val isHeading = !isFenced && LineMarks.of(line = line).isSectionHeading

                if (isHeading) {
                    Section(
                        heading = line,
                        number = section.number + 1
                    )
                } else {
                    section
                }
            }
            .drop(n = 1)

        // A table's header, ruled by the line under it, is no entry: "| Bill | Amount | Due | Paid |" is no bill to
        // mark paid.
        return lines
            .zip(other = sections)
            .filterIndexed { index, (line, _) ->
                val isRuled = isRule(line = lines.getOrNull(index = index + 1).orEmpty())

                !fenced[index] &&
                    isEntry(line = line) &&
                    !isRuled
            }
            .map { (line, section) ->
                Entry(
                    line = line,
                    kind = kindOf(line = line),
                    heading = section.heading,
                    section = section.number
                )
            }
    }

    // A list item, a task, a numbered item or a table row that writes something: neither the table's rule nor an
    // empty row. A quote's lines, a callout's too, are left as written: the chat changes the note's own lists.
    private fun isEntry(line: String): Boolean {
        val marks = LineMarks.of(line = line)
        val isRow = marks.isTableRow && line.any { it !in RULE }
        val isItem = marks.isListItem && marks.text.isNotBlank()
        return marks.quoteDepth == 0 && (isRow || isItem)
    }

    // The row under a table's heading row: its cells hold only dashes and colons, a dash at least ("|---|:-:|"),
    // while an empty row ("|  |  |") holds none.
    private fun isRule(line: String): Boolean =
        LineMarks.of(line = line).isTableRow &&
            line.all { it in RULE } &&
            DASH in line

    private fun kindOf(line: String): NoteEntryKind {
        val marks = LineMarks.of(line = line)

        return when {
            marks.isTableRow -> NoteEntryKind.ROW
            marks.isTask -> NoteEntryKind.TASK
            else -> NoteEntryKind.ITEM
        }
    }

    private data class Section(
        val heading: String = "",
        val number: Int = 0
    )

    private const val RULE = "|-: "
    private const val DASH = '-'
    private const val SHOWN = 140
}
