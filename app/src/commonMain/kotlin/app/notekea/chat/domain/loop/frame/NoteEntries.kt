package app.notekea.chat.domain.loop.frame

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
        // The frontmatter's lists are no entries: "tags:" then "- book" in a block (the code review of 2026-11-30).
        val lines = NoteDocument
            .fromText(text = text)
            .body
            .lineSequence()
            .map { it.trim() }
            .toList()

        // A line inside a fenced block of code is neither a heading nor an entry (the code review of 2026-11-30).
        val fenced = lines
            .runningFold(initial = false) { isIn, line ->
                if (line.startsWith(prefix = FENCE)) !isIn else isIn
            }
            .drop(n = 1)
            .zip(other = lines) { isIn, line ->
                isIn || line.startsWith(prefix = FENCE)
            }

        val sections = lines
            .zip(other = fenced)
            .runningFold(initial = Section()) { section, (line, isFenced) ->
                val isHeading = !isFenced && HEADING.containsMatchIn(input = line)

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

        // The Gemma E4B marked "| Bill | Amount | Due | Paid |" as the water bill to mark paid (the frame alone,
        // 2026-11-24).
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
    // empty row.
    private fun isEntry(line: String): Boolean {
        val isRow = line.startsWith(prefix = ROW) && line.any { it !in RULE }
        return isRow || ITEM.containsMatchIn(input = line)
    }

    // The row under a table's heading row: its cells hold only dashes and colons, a dash at least ("|---|:-:|"),
    // while an empty row ("|  |  |") holds none.
    private fun isRule(line: String): Boolean =
        line.startsWith(prefix = ROW) &&
            line.all { it in RULE } &&
            DASH in line

    private fun kindOf(line: String): NoteEntryKind = when {
        line.startsWith(prefix = ROW) -> NoteEntryKind.ROW
        TASK.containsMatchIn(input = line) -> NoteEntryKind.TASK
        else -> NoteEntryKind.ITEM
    }

    private data class Section(
        val heading: String = "",
        val number: Int = 0
    )

    private val TASK = Regex(pattern = "^[-*+]\\s\\[.]\\s")
    private val ITEM = Regex(pattern = "^([-*+]\\s|\\d+[.)]\\s)")

    // A heading is "#" to "######" then a space: "#pedidos" is a tag (the code review of 2026-11-30).
    private val HEADING = Regex(pattern = "^#{1,6}\\s")
    private const val FENCE = "```"
    private const val ROW = "|"
    private const val RULE = "|-: "
    private const val DASH = '-'
    private const val SHOWN = 140
}
