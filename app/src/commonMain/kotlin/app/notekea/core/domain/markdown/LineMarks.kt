package app.notekea.core.domain.markdown

/**
 * What opens a Markdown line before its words, for every reader but the editor: indent, quote marks with a callout
 * header, then a heading's marks, a list marker with a task box, or a table's pipe.
 */
class LineMarks private constructor(
    private val line: String,
    private val match: MatchResult
) {
    val indent: String get() = groupOf(INDENT)

    val quoteDepth: Int get() = groupOf(index = QUOTES).count { it == MarkdownSyntax.QUOTE_MARK }

    val isCallout: Boolean get() = groupOf(CALLOUT).isNotEmpty()

    /** 1 to 6; 0 for a line that is no heading. */
    val headingLevel: Int get() = groupOf(HEADING).length

    /** `-`, `1.`; empty for a line that is no item. */
    val marker: String get() = groupOf(MARKER)

    /** What a task's box holds (`' '`, `'x'`, `'/'`); null for a line that is no task. */
    val taskState: Char? get() = groupOf(STATE).firstOrNull()

    val isTableRow: Boolean get() = groupOf(PIPE).isNotEmpty()

    /** Where the marks after the quotes start: a heading's, a list marker, a table's pipe; or the words. */
    val blockStart: Int
        get() = match.groups[QUOTES]
            ?.range
            ?.last
            ?.plus(other = 1) ?: indent.length

    /** Where an item's words start with its task box kept. */
    val boxStart: Int get() = match.groups[BOX]?.range?.first ?: textStart

    val textStart: Int get() = match.range.last + 1

    /** Where a list item's or quote's words start; a heading's `#` and a row's pipe stay with the words. */
    val itemTextStart: Int get() = if (isHeading || isTableRow) blockStart else textStart

    val text: String get() = line.substring(textStart)

    val isHeading: Boolean get() = headingLevel > 0

    /** A heading outside quotes and callouts, as the outline shows it. */
    val isSectionHeading: Boolean get() = isHeading && quoteDepth == 0
    val isListItem: Boolean get() = marker.isNotEmpty()
    val isNumbered: Boolean get() = marker.firstOrNull()?.isDigit() == true
    val isTask: Boolean get() = taskState != null

    /** A task Obsidian reads as one: its box holds a space, `x` or `X`. */
    val isCheckbox: Boolean get() = taskState == MarkdownSyntax.TASK_OPEN_STATE || isDone
    val isDone: Boolean get() = taskState?.let {
        it in MarkdownSyntax.TASK_DONE_STATES
    } == true

    /** A bulleted item's words with its task box kept, outside quotes; null for any other line or an empty item. */
    val bulletText: String?
        get() = line.substring(startIndex = boxStart).takeIf {
            isListItem &&
                !isNumbered &&
                quoteDepth == 0 &&
                it.isNotBlank()
        }

    val isMarked: Boolean get() = textStart > indent.length

    /** Without the closing `#`s (`## Rent ##`); empty for a line that is no heading. */
    val headingTitle: String
        get() = if (isHeading) withoutClosingMarks(text).trim() else ""

    /**
     * Whether the line opens, past its indent, with a heading's or a tag's `#`; `#1` and `##x` are words, and a tag
     * after a marker, box, quote or pipe is content.
     */
    val isHeadingOrTag: Boolean
        get() {
            val tag = MarkdownSyntax.TAG.find(line, indent.length)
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
        private val ESCAPE_AT = Regex("^[ \\t]*\\d{0,9}")

        private val MARKS = marksOf(GAP)
        private val MARKS_LOOSE_BOX = marksOf(BOX_GAP)
        private val CLOSING_MARKS = Regex("(?:^|[ \\t]+)#+[ \\t]*$")

        private fun marksOf(boxGap: String): Regex = Regex(
            "^([ \\t]*)((?:>[ \\t]*)++(${MarkdownSyntax.CALLOUT_HEADER_PATTERN}[ \\t]*)?)?" +
                "(?:(#{1,6})$GAP|(${MarkdownSyntax.LIST_MARKER_PATTERN})$GAP" +
                "(\\[([^\\]\\n])]$boxGap)?|(\\|)[ \\t]*)?"
        )

        /**
         * A task's box needs a space or the line's end after it, as Obsidian reads one; with [isBoxGapNeeded] false
         * (model output), `- [ ]Buy milk` is a task too.
         */
        fun of(line: String, isBoxGapNeeded: Boolean = true): LineMarks = LineMarks(
            line,
            (if (isBoxGapNeeded) MARKS else MARKS_LOOSE_BOX).find(line)
                ?: error("every line has marks, if only none")
        )

        /**
         * [words] after [marks], their first mark escaped as CommonMark does (`1\. Step`, `\> quoted`), so they read
         * back whole through [unescaped].
         */
        fun escaped(words: String, marks: String = ""): String {
            if (!isEscapeNeeded(words, marks)) return words

            val at = escapeAt(words)

            return words.substring(
                startIndex = 0,
                endIndex = at
            ) + ESCAPE + words.substring(at)
        }

        /** The exact inverse of [escaped]: a backslash it would not have written (`\*Note\*:`, `1\.5 kg`) stays. */
        fun unescaped(words: String, marks: String = ""): String {
            val at = escapeAt(words)

            if (!words.startsWith(ESCAPE, at)) return words

            val written = words.removeRange(
                at,
                at + ESCAPE.length
            )

            val isWritten = isEscapeNeeded(written, marks) &&
                escapeAt(words = written) == at

            return if (isWritten) written else words
        }

        /**
         * Whether [escaped] escapes [words]: a mark or a box opens them, or would once its backslashes are read away.
         * One pass, never recursive.
         */
        private fun isEscapeNeeded(words: String, marks: String): Boolean {
            var read = words

            while (!opensMark(read, marks)) {
                val at = escapeAt(read)
                if (!read.startsWith(ESCAPE, at)) return false

                read = read.removeRange(
                    at,
                    at + ESCAPE.length
                )

                // `\1. Step` is no escape [escaped] writes: it puts the backslash past the digits, `1\. Step`.
                if (escapeAt(words = read) != at) return false
            }

            return true
        }

        private fun opensMark(words: String, marks: String): Boolean {
            val isMarkOpening = of(line = words).itemTextStart > 0
            val isBoxOpening = of(line = marks + words).itemTextStart > marks.length
            return isMarkOpening || isBoxOpening
        }

        /** Past the indent and an ordered marker's digits. */
        private fun escapeAt(words: String): Int = ESCAPE_AT
            .find(words)
            ?.range
            ?.last
            ?.plus(other = 1) ?: 0

        /**
         * Whether [line] is the heading [written], by level and title, tolerating extra spaces and closing `#`s;
         * outside quotes.
         */
        fun isHeadingLine(line: String, written: String): Boolean {
            val heading = of(written)
            val marks = of(line)

            return marks.indent.isEmpty() &&
                marks.quoteDepth == 0 &&
                marks.headingLevel == heading.headingLevel &&
                marks.headingTitle == heading.headingTitle
        }

        /** The range of the first line of [text] that [isHeadingLine], without its line break; null for none. */
        fun headingLineIn(text: String, written: String): IntRange? {
            var start = 0

            text.split('\n').forEach { line ->
                val end = start + line.length
                if (isHeadingLine(line, written)) return start until end
                start += line.length + 1
            }

            return null
        }

        /**
         * Whether [text] is only marks, nested ones too (`- - `, `- 1. `), then no letter or digit. Digits alone
         * (`12345`) are a word.
         */
        fun isOnlyMarks(text: String): Boolean {
            var marks = of(text)
            var words = text

            while (marks.isMarked) {
                words = marks.text
                marks = of(words)
            }

            return words.none { it.isLetterOrDigit() }
        }

        fun withoutClosingMarks(text: String): String = CLOSING_MARKS.replace(
            text,
            ""
        )
    }
}
