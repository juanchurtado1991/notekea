package app.notekea.chat.domain.frame

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.NoteDocument

/**
 * The entries of a note's text: its list items, tasks and table rows, each with the section it is in. A table's
 * heading row, the one above its rule, names the columns: it is no entry.
 */
internal object NoteEntries {
    fun of(text: String): List<FrameEntry> {
        // The frontmatter's lists are no entries: "tags:" then "- book" in a block.
        val written = NoteDocument.fromText(text).body.lines()

        // A line inside a fenced block of code is neither a heading nor an entry.
        val fenced = fencedIn(written)
        val lines = written.map { it.trim() }

        // A table's header, ruled by the line under it, is no entry: "| Bill | Amount | Due | Paid |" is no bill to
        // mark paid.
        return lines
            .zip(other = sectionsOf(written))
            .filterIndexed { index, (line, _) ->
                val isRuled = isRule(lines.getOrNull(index + 1).orEmpty())

                !fenced[index] &&
                    isEntry(line) &&
                    !isRuled
            }.map { (line, section) -> FrameEntry(line, section) }
    }

    /** Every line of [body], an entry or not, with the headings it is under. */
    fun placedIn(body: List<String>): List<FrameEntry> =
        body.zip(sectionsOf(body)) { line, section -> FrameEntry(line.trim(), section) }

    /** Those of [lines], a note's in their order, that write something: no heading, no rule nor the row above one. */
    fun writing(lines: List<FrameEntry>): List<FrameEntry> = lines.filterIndexed { at, one ->
        val next = lines.getOrNull(at + 1)?.line.orEmpty()
        val isOverRule = next.isNotEmpty() && isBlankOrRule(next)
        !isBlankOrRule(one.line) && !isOverRule && !LineMarks.of(one.line).isSectionHeading
    }

    /** Whether [line] writes nothing, or is the rule of a table. */
    fun isBlankOrRule(line: String): Boolean = line.all { it in RULE }

    /** The headings each of [body]'s lines is under, the outermost first; empty before the first one. */
    fun sectionsOf(body: List<String>): List<String> = body
        .zip(other = fencedIn(body))
        .runningFold(initial = emptyList<Pair<Int, String>>()) { above, (line, isFenced) ->
            val marks = LineMarks.of(line.trim())
            val level = marks.headingLevel
            val isHeading = !isFenced && marks.isSectionHeading
            if (isHeading) above.filter { it.first < level } + (level to marks.headingTitle) else above
        }.drop(1)
        .map { above -> above.joinToString(UNDER) { it.second } }

    /** The headings [section] once the one called [old] is called [new]; none in its place when [new] is empty. */
    fun renamed(section: String, old: String, new: String): String = section
        .split(UNDER)
        .map { if (it == old) new else it }
        .filter { it.isNotEmpty() }
        .joinToString(UNDER)

    /** Whether each of [lines] is of a fenced block of code. */
    fun fencedIn(lines: List<String>): List<Boolean> {
        val fences = FenceTracker()
        return lines.map { fences.read(it) }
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

    /** Between a heading and one under it, as a section is written. */
    const val UNDER = " › "

    private const val RULE = "|-: "
    private const val DASH = '-'
}
