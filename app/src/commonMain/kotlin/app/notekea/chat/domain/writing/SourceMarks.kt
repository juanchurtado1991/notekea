package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.MarkdownCode

/**
 * The mark the model points at a numbered page or source with, `[@2]`: a sign no note writes, so a person's own `[2]`,
 * `[[12]]` or footnote is never taken for one, and in code it is code. The code writes each mark's link; none is shown.
 */
internal object SourceMarks {
    // One mark, of one source or several: "[@1]", "[@1, @3]". After an "@" it is a list of code's: "@[@1, @2]".
    private const val MARK = """(?<!@)\[@\d{1,3}(?:[ \t]*[,;][ \t]*@?\d{1,3})*]"""

    // Marks in a row with the spaces before them, the brackets around them alone, and the space before a full stop;
    // what must end the line goes with them when they are written after it.
    private val RUN = Regex(
        "(${LineEnding.PATTERN})" +
            """([ \t]*)(\([ \t]*)?($MARK(?:[ \t]*,?[ \t]*$MARK)*)([ \t]*\))?(?:[ \t]+(?=[.,;:!?]+(?:\s|$)))?"""
    )

    // A mark still being written, or cut short, at the very end: " [@", "([@1, ". A lone "[" is any text's.
    private val UNFINISHED = Regex("""[ \t]*(?:\([ \t]*)?(?<!@)\[@[\d@,;\[ \t]*$""")

    private val NUMBER = Regex("""\d+""")

    private const val ENDING = 1
    private const val BEFORE = 2
    private const val OPEN = 3
    private const val MARKS = 4
    private const val CLOSE = 5

    /** The mark of source [number], as the model is shown it. */
    fun of(number: Int): String = "[@$number]"

    /** The numbers [text] points at, in order. */
    fun numbersIn(text: String): List<Int> {
        val code = MarkdownCode.rangesOf(text)

        return RUN
            .findAll(text)
            .filterNot { MarkdownCode.isWithin(it.range, code) }
            .flatMap { numbersOf(it) }
            .toList()
    }

    /**
     * [text] with each mark as [linkOf] its number, after a space; a mark of no source goes with its brackets, and so
     * does one left unfinished at the end.
     */
    fun linked(text: String, linkOf: (number: Int) -> String?): String {
        val code = MarkdownCode.rangesOf(text)

        val whole = UNFINISHED.replace(text) { mark ->
            if (MarkdownCode.isWithin(mark.range, code)) mark.value else ""
        }

        return RUN.replace(whole) { run ->
            if (MarkdownCode.isWithin(run.range, code)) run.value else shownOf(run, whole, linkOf)
        }
    }

    // What the marks of [run], in [text], are shown as.
    private fun shownOf(run: MatchResult, text: String, linkOf: (number: Int) -> String?): String {
        val links = numbersOf(run)
            .distinct()
            .mapNotNull(linkOf)
            .joinToString(" ")

        val open = run.groupValues[OPEN].trim()
        val close = run.groupValues[CLOSE].trim()
        val isBracketed = open.isNotEmpty() && close.isNotEmpty()
        val shown = if (links.isEmpty() && isBracketed) "" else "$open$links$close"

        val start = run.range.first
        val isAtStart = start == 0 || text[start - 1] == '\n'

        val space = when {
            isAtStart -> run.groupValues[BEFORE]
            shown.isEmpty() || shown == close -> ""
            else -> " "
        }

        return space + shown + run.groupValues[ENDING]
    }

    /** [text] with no mark, where a link has no place. */
    fun without(text: String): String = linked(text) { null }

    private fun numbersOf(run: MatchResult): List<Int> = NUMBER
        .findAll(run.groupValues[MARKS])
        .map { it.value.toInt() }
        .toList()
}
