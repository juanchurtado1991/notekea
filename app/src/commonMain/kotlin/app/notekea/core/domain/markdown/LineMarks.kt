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

    /**
     * Where the words of a list item or a quote start, past its indent, quotes, marker and box; a heading's `#` and a
     * row's pipe stay with the words. What is before it is kept as written when the words are written again.
     */
    val itemTextStart: Int get() = if (isHeading || isTableRow) blockStart else textStart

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

    /**
     * A bulleted item's words (`- `, `* `, `+ `) with a task's box kept, outside quotes: a line of a list the app
     * writes, as the memory's; null for any other line or an empty item.
     */
    val bulletText: String?
        get() = line.substring(startIndex = boxStart).takeIf {
            isListItem &&
                !isNumbered &&
                quoteDepth == 0 &&
                it.isNotBlank()
        }

    /** Whether anything opens the line: a quote, a heading, an item or a table's pipe. */
    val isMarked: Boolean get() = textStart > indent.length

    /** A heading's title, without the `#` that may close it (`## Rent ##`); empty for a line that is no heading. */
    val headingTitle: String
        get() = if (isHeading) withoutClosingMarks(text = text).trim() else ""

    /**
     * Whether the line opens, past its indent, with a `#` that is a mark: a section's heading, or a tag's (`#trip`). A
     * reader of a note's words skips both; a `#` that is neither (`#1`, `##x`) is a word, and a tag after a list's
     * marker, a box, a quote or a table's pipe (`- [ ] #task Buy milk`, `| #rent | 870 |`) is part of what they say.
     */
    val isHeadingOrTag: Boolean
        get() {
            val tag = MarkdownSyntax.TAG.find(input = line, startIndex = indent.length)
            return isSectionHeading || tag?.range?.first == indent.length
        }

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

        // A box written close to its words; one with "(" right after it opens a link's target ("[X](https://x.com)").
        private const val BOX_GAP = "(?!\\()[ \\t]*"
        private const val ESCAPE = "\\"

        // Where [escaped] puts its backslash: past the indent and an ordered marker's digits (`1\.`, `\>`, `\[x]`).
        private val ESCAPE_AT = Regex(pattern = "^[ \\t]*\\d{0,9}")

        private val MARKS = marksOf(boxGap = GAP)
        private val MARKS_LOOSE_BOX = marksOf(boxGap = BOX_GAP)
        private val CLOSING_MARKS = Regex(pattern = "(?:^|[ \\t]+)#+[ \\t]*$")

        private fun marksOf(boxGap: String): Regex = Regex(
            pattern = "^([ \\t]*)((?:>[ \\t]*)+(${MarkdownSyntax.CALLOUT_HEADER_PATTERN}[ \\t]*)?)?" +
                "(?:(#{1,6})$GAP|(${MarkdownSyntax.LIST_MARKER_PATTERN})$GAP" +
                "(\\[([^\\]\\n])]$boxGap)?|(\\|)[ \\t]*)?"
        )

        /**
         * The marks that open [line]. A task's box needs a space or the line's end after it, as Obsidian reads one;
         * with [isBoxGapNeeded] false, for what a model writes rather than a note, `- [ ]Buy milk` is a task too.
         */
        fun of(line: String, isBoxGapNeeded: Boolean = true): LineMarks = LineMarks(
            line = line,
            match = (if (isBoxGapNeeded) MARKS else MARKS_LOOSE_BOX).find(input = line)
                ?: error("every line has marks, if only none")
        )

        /**
         * [words] put after a line's [marks], their first mark escaped as CommonMark escapes it (`1\. Step`,
         * `\> quoted`, `- \[1] Smith`), so they read back whole through [unescaped]; other words stay as written.
         */
        fun escaped(words: String, marks: String = ""): String {
            if (!isEscapeNeeded(words = words, marks = marks)) return words

            val at = escapeAt(words = words)

            return words.substring(
                startIndex = 0,
                endIndex = at
            ) + ESCAPE + words.substring(startIndex = at)
        }

        /**
         * [words] after [marks] as [escaped] wrote them, their first mark as written: its exact inverse, so a backslash
         * [escaped] would not have written (`\*Note\*:`, `1\.5 kg`, `\-5 C`) stays.
         */
        fun unescaped(words: String, marks: String = ""): String {
            val at = escapeAt(words = words)

            if (!words.startsWith(prefix = ESCAPE, startIndex = at)) return words

            val written = words.removeRange(
                startIndex = at,
                endIndex = at + ESCAPE.length
            )

            val isWritten = isEscapeNeeded(words = written, marks = marks) &&
                escapeAt(words = written) == at

            return if (isWritten) written else words
        }

        /**
         * Whether [escaped] escapes [words]: a mark or a box opens them, or would once the backslashes it put there,
         * each where it writes one, are read away. One pass however long the run: `\\\…- x` never recurses.
         */
        private fun isEscapeNeeded(words: String, marks: String): Boolean {
            var read = words

            while (!opensMark(words = read, marks = marks)) {
                val at = escapeAt(words = read)
                if (!read.startsWith(prefix = ESCAPE, startIndex = at)) return false

                read = read.removeRange(
                    startIndex = at,
                    endIndex = at + ESCAPE.length
                )

                // `\1. Step` is no escape [escaped] writes: it puts the backslash past the digits, `1\. Step`.
                if (escapeAt(words = read) != at) return false
            }

            return true
        }

        /** Whether a mark opens [words], or a box does after [marks]. */
        private fun opensMark(words: String, marks: String): Boolean {
            val isMarkOpening = of(line = words).itemTextStart > 0
            val isBoxOpening = of(line = marks + words).itemTextStart > marks.length
            return isMarkOpening || isBoxOpening
        }

        /** Where [escaped] puts its backslash in [words]: past the indent and an ordered marker's digits. */
        private fun escapeAt(words: String): Int = ESCAPE_AT
            .find(input = words)
            ?.range
            ?.last
            ?.plus(other = 1) ?: 0

        /**
         * Whether [line] is the heading [written] (`## Pages`) as a heading reads: its level and title, opening the
         * line outside quotes, a tab or more spaces after the `#`s and closing `#`s too (`##  Pages`, `## Pages ##`).
         */
        fun isHeadingLine(line: String, written: String): Boolean {
            val heading = of(line = written)
            val marks = of(line = line)

            return marks.indent.isEmpty() &&
                marks.quoteDepth == 0 &&
                marks.headingLevel == heading.headingLevel &&
                marks.headingTitle == heading.headingTitle
        }

        /** Where the first line of [text] that [isHeadingLine] is, its line break left out; null for none. */
        fun headingLineIn(text: String, written: String): IntRange? {
            var start = 0

            text.split('\n').forEach { line ->
                val end = start + line.length
                if (isHeadingLine(line = line, written = written)) return start until end
                start += line.length + 1
            }

            return null
        }

        /**
         * Whether [text] is only marks, what opens a line before its first word: a line's marks, nested ones too
         * (`- - `, `- 1. `), then no letter or digit (`**`, `[x]`, `...`). Digits alone (`12345`) are a word.
         */
        fun isOnlyMarks(text: String): Boolean {
            var marks = of(line = text)
            var words = text

            while (marks.isMarked) {
                words = marks.text
                marks = of(line = words)
            }

            return words.none { it.isLetterOrDigit() }
        }

        /** A heading's [text] without the run of `#` that may close it (`Rent ##`), as [headingTitle] reads it. */
        fun withoutClosingMarks(text: String): String = CLOSING_MARKS.replace(
            input = text,
            replacement = ""
        )
    }
}
