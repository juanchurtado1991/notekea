package app.notekea.core.common.markdown

class LineMarks private constructor(private val line: String, private val match: MatchResult) {
    val indent: String get() = groupOf(INDENT)

    val quoteDepth: Int get() = groupOf(index = QUOTES).count { it == MarkdownSyntax.QUOTE_MARK }

    val isCallout: Boolean get() = groupOf(CALLOUT).isNotEmpty()

    val headingLevel: Int get() = groupOf(HEADING).length

    val marker: String get() = groupOf(MARKER)

    val taskState: Char? get() = groupOf(STATE).firstOrNull()

    val isTableRow: Boolean get() = groupOf(PIPE).isNotEmpty()

    val blockStart: Int
        get() = match.groups[QUOTES]
            ?.range
            ?.last
            ?.plus(other = 1) ?: indent.length

    val boxStart: Int get() = match.groups[BOX]?.range?.first ?: textStart

    val textStart: Int get() = match.range.last + 1

    val itemTextStart: Int get() = if (isHeading || isTableRow) blockStart else textStart

    val text: String get() = line.substring(textStart)

    val isHeading: Boolean get() = headingLevel > 0

    val isSectionHeading: Boolean get() = isHeading && quoteDepth == 0
    val isListItem: Boolean get() = marker.isNotEmpty()
    val isNumbered: Boolean get() = marker.firstOrNull()?.isDigit() == true
    val isTask: Boolean get() = taskState != null

    val isCheckbox: Boolean get() = taskState == MarkdownSyntax.TASK_OPEN_STATE || isDone
    val isDone: Boolean get() = taskState?.let {
        it in MarkdownSyntax.TASK_DONE_STATES
    } == true

    val bulletText: String?
        get() = line.substring(startIndex = boxStart).takeIf {
            isListItem &&
                !isNumbered &&
                quoteDepth == 0 &&
                it.isNotBlank()
        }

    val isMarked: Boolean get() = textStart > indent.length

    val headingTitle: String
        get() = if (isHeading) withoutClosingMarks(text).trim() else ""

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

        // A "(" right after a box means a link ("[X](https://x.com)"), not a task.
        private const val BOX_GAP = "(?!\\()[ \\t]*"
        private const val ESCAPE = "\\"

        private val ESCAPE_AT = Regex("^[ \\t]*\\d{0,9}")

        private val MARKS = marksOf(GAP)
        private val MARKS_LOOSE_BOX = marksOf(BOX_GAP)
        private val CLOSING_MARKS = Regex("(?:^|[ \\t]+)#+[ \\t]*$")

        private fun marksOf(boxGap: String): Regex = Regex(
            "^([ \\t]*)((?:>[ \\t]*)++(${MarkdownSyntax.CALLOUT_HEADER_PATTERN}[ \\t]*)?)?" +
                "(?:(#{1,6})$GAP|(${MarkdownSyntax.LIST_MARKER_PATTERN})$GAP" +
                "(\\[([^\\]\\n])]$boxGap)?|(\\|)[ \\t]*)?"
        )

        /** With [isBoxGapNeeded] false, for model output, `- [ ]Buy milk` is a task too. */
        fun of(line: String, isBoxGapNeeded: Boolean = true): LineMarks = LineMarks(
            line,
            (if (isBoxGapNeeded) MARKS else MARKS_LOOSE_BOX).find(line)
                ?: error("every line has marks, if only none")
        )

        fun escaped(words: String, marks: String = ""): String {
            if (!isEscapeNeeded(words, marks)) return words

            val at = escapeAt(words)

            return words.substring(startIndex = 0, endIndex = at) + ESCAPE + words.substring(at)
        }

        /** Removes only the backslashes that escaping would have written. */
        fun unescaped(words: String, marks: String = ""): String {
            val at = escapeAt(words)

            if (!words.startsWith(ESCAPE, at)) return words

            val written = words.removeRange(at, at + ESCAPE.length)

            val isWritten = isEscapeNeeded(written, marks) &&
                escapeAt(words = written) == at

            return if (isWritten) written else words
        }

        private fun isEscapeNeeded(words: String, marks: String): Boolean {
            var read = words

            while (!opensMark(read, marks)) {
                val at = escapeAt(read)
                if (!read.startsWith(ESCAPE, at)) return false

                read = read.removeRange(at, at + ESCAPE.length)

                if (escapeAt(words = read) != at) return false
            }

            return true
        }

        private fun opensMark(words: String, marks: String): Boolean {
            val isMarkOpening = of(line = words).itemTextStart > 0
            val isBoxOpening = of(line = marks + words).itemTextStart > marks.length
            return isMarkOpening || isBoxOpening
        }

        private fun escapeAt(words: String): Int = ESCAPE_AT
            .find(words)
            ?.range
            ?.last
            ?.plus(other = 1) ?: 0

        fun isHeadingLine(line: String, written: String): Boolean {
            val heading = of(written)
            val marks = of(line)

            return marks.indent.isEmpty() &&
                marks.quoteDepth == 0 &&
                marks.headingLevel == heading.headingLevel &&
                marks.headingTitle == heading.headingTitle
        }

        fun headingLineIn(text: String, written: String): IntRange? {
            var start = 0

            text.split('\n').forEach { line ->
                val end = start + line.length
                if (isHeadingLine(line, written)) return start until end
                start += line.length + 1
            }

            return null
        }

        fun isOnlyMarks(text: String): Boolean {
            var marks = of(text)
            var words = text

            while (marks.isMarked) {
                words = marks.text
                marks = of(words)
            }

            return words.none { it.isLetterOrDigit() }
        }

        fun withoutClosingMarks(text: String): String = CLOSING_MARKS.replace(text, "")
    }
}
