package app.notekea.core.domain.markdown

/**
 * What opens a Markdown line before its own words, read once for every reader that is not the editor: the indent,
 * the quote marks with a callout's header after them, then a heading's marks, a list item's marker with a task's box,
 * or a table row's pipe. A reader that needs less asks for it: an unindented heading, a task of one state.
 */
class LineMarks private constructor(
    private val line: String,
    private val match: MatchResult
) {
    /** The spaces and tabs before anything else. */
    val indent: String get() = groupOf(index = INDENT)

    /** How many quote marks (`>`) open the line. */
    val quoteDepth: Int get() = groupOf(index = QUOTES).count { it == MarkdownSyntax.QUOTE_MARK }

    /** Whether a callout's header (`[!note]`) follows the quote marks. */
    val isCallout: Boolean get() = groupOf(index = CALLOUT).isNotEmpty()

    /** A heading's level, 1 to 6; 0 for a line that is no heading. */
    val headingLevel: Int get() = groupOf(index = HEADING).length

    /** A list item's marker (`-`, `1.`); empty for a line that is no item. */
    val marker: String get() = groupOf(index = MARKER)

    /** A task's state, what its box holds (`' '`, `'x'`, `'/'`); null for a line that is no task. */
    val taskState: Char? get() = groupOf(index = STATE).firstOrNull()

    /** Whether the line is a table's row: it opens with a pipe. */
    val isTableRow: Boolean get() = groupOf(index = PIPE).isNotEmpty()

    /** Where the marks after the quotes start: a heading's, a list item's marker, a table's pipe; or the words. */
    val blockStart: Int
        get() = match.groups[QUOTES]?.range?.last?.plus(other = 1) ?: indent.length

    /** Past a list item's marker, where its words start with a task's box kept: for a reader that shows the state. */
    val boxStart: Int get() = match.groups[BOX]?.range?.first ?: textStart

    /** Where the line's own words start, past every mark. */
    val textStart: Int get() = match.range.last + 1

    /** The line's own words, past every mark. */
    val text: String get() = line.substring(startIndex = textStart)

    val isHeading: Boolean get() = headingLevel > 0

    /** A heading outside quotes and callouts: one that opens a section of the note, as its outline shows it. */
    val isSectionHeading: Boolean get() = isHeading && quoteDepth == 0
    val isListItem: Boolean get() = marker.isNotEmpty()
    val isNumbered: Boolean get() = marker.firstOrNull()?.isDigit() == true
    val isTask: Boolean get() = taskState != null

    /** A task Obsidian reads as one: its box holds a space, `x` or `X`. */
    val isCheckbox: Boolean get() = taskState == MarkdownSyntax.TASK_OPEN_STATE || isDone
    val isDone: Boolean get() = taskState?.let {
        it in MarkdownSyntax.TASK_DONE_STATES
    } == true

    /** Whether anything opens the line: a quote, a heading, an item or a table's pipe. */
    val isMarked: Boolean get() = textStart > indent.length

    /** A heading's title, without the `#` that may close it (`## Rent ##`); empty for a line that is no heading. */
    val headingTitle: String
        get() = if (isHeading) CLOSING_MARKS.replace(input = text, replacement = "").trim() else ""

    private fun groupOf(index: Int): String = match.groups[index]?.value.orEmpty()

    companion object {
        private const val INDENT = 1
        private const val QUOTES = 2
        private const val CALLOUT = 3
        private const val HEADING = 4
        private const val MARKER = 5
        private const val BOX = 6
        private const val STATE = 7
        private const val PIPE = 8
        private const val GAP = "(?:[ \\t]+|$)"

        private val MARKS = Regex(
            pattern = "^([ \\t]*)((?:>[ \\t]*)+(\\[![^\\]\\n]*][+-]?[ \\t]*)?)?" +
                "(?:(#{1,6})$GAP|(${MarkdownSyntax.LIST_MARKER_PATTERN})$GAP(\\[([^\\]\\n])]$GAP)?|(\\|)[ \\t]*)?"
        )
        private val CLOSING_MARKS = Regex(pattern = "(?:^|[ \\t]+)#+[ \\t]*$")

        /** The marks that open [line]. */
        fun of(line: String): LineMarks = LineMarks(
            line = line,
            match = MARKS.find(input = line) ?: error("every line has marks, if only none")
        )
    }
}
