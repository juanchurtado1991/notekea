package app.notekea.chat.domain.writing

/**
 * The mark the model points at a numbered page or source with, `[@2]`: a sign no note writes, so a person's own `[2]`,
 * `[[12]]` or footnote is never taken for one. The code writes each mark's link; none is ever shown.
 */
internal object SourceMarks {
    // One mark, of one source or several: "[@1]", "[@1, @3]".
    private const val MARK = """\[@\d{1,3}(?:[ \t]*[,;][ \t]*@?\d{1,3})*]"""

    // Marks in a row with the spaces before them, the brackets around them alone, and the space before a full stop.
    private val RUN = Regex(
        """([ \t]*)(\([ \t]*)?($MARK(?:[ \t]*,?[ \t]*$MARK)*)([ \t]*\))?(?:[ \t]+(?=[.,;:!?]+(?:\s|$)))?"""
    )

    private val NUMBER = Regex("""\d+""")

    private const val BEFORE = 1
    private const val OPEN = 2
    private const val MARKS = 3
    private const val CLOSE = 4

    /** The mark of source [number], as the model is shown it. */
    fun of(number: Int): String = "[@$number]"

    /** The numbers [text] points at, in order. */
    fun numbersIn(text: String): List<Int> = RUN
        .findAll(text)
        .flatMap { numbersOf(it) }
        .toList()

    /** [text] with each mark as [linkOf] its number, after a space; a mark of no source goes with its brackets. */
    fun linked(text: String, linkOf: (number: Int) -> String?): String = RUN.replace(text) { run ->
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

        space + shown
    }

    /** [text] with no mark, where a link has no place. */
    fun without(text: String): String = linked(text) { null }

    private fun numbersOf(run: MatchResult): List<Int> = NUMBER
        .findAll(run.groupValues[MARKS])
        .map { it.value.toInt() }
        .toList()
}
