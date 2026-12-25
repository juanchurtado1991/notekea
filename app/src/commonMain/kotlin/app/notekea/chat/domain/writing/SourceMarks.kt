package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.MarkdownCode
import app.notekea.core.domain.markdown.MarkdownPatterns

/**
 * The mark the model points at a numbered page or source with, `[@2]`: a sign no note writes, so a person's own `[2]`,
 * `[[12]]` or footnote is never taken for one, and in code it is code. The code writes each mark's link; none is shown.
 */
internal object SourceMarks {
    // One mark, of one source or several: "[@1]", "[@1, @3]". After an "@" it is a list of code's: "@[@1, @2]".
    private const val MARK = """(?<!@)\[@\d{1,3}(?:[ \t]*[,;][ \t]*@?\d{1,3})*+]"""

    // Marks in a row, each as a link's words or not: "[@1](https://…)". The code writes the link, so the address goes.
    // Possessive, or many of them would overflow the stack.
    private val ONE = MarkdownPatterns.withTarget(MARK)
    private val ROW = """$ONE(?:[ \t]*,?[ \t]*$ONE)*+"""

    // In a note link's brackets too: "[[@1]]".
    private val WRAPPED = MarkdownPatterns.withTarget(MarkdownPatterns.inBrackets(ROW))

    // Marks in a row with the spaces before them and the brackets around them alone.
    private val MARKS_ALONE = """([ \t]*+)(\([ \t]*+)?($WRAPPED|$ROW)([ \t]*\))?"""

    // With the space before a full stop too.
    private val RUN = Regex("""$MARKS_ALONE(?:[ \t]+(?=[.,;:!?]+(?:\s|$)))?""")

    // A line that ends in marks, and the blanks after them.
    private val MARKED_LINE = Regex("""^(.*?)($MARKS_ALONE)([ \t]*)$""", RegexOption.MULTILINE)

    // A mark still being written, or cut short, at the very end: " [@", "([@1, ". A lone "[" is any text's.
    private const val CUT = """(?<!@)\[@[\d@,;\[ \t]*"""
    private val UNFINISHED = Regex("""[ \t]*+(?:\([ \t]*+)?(?:$CUT|${MarkdownPatterns.inBrackets(CUT)})$""")

    private val ONE_MARK = Regex(MARK)
    private val NUMBER = Regex("""\d+""")

    private const val BEFORE = 1
    private const val OPEN = 2
    private const val MARKS = 3
    private const val CLOSE = 4

    // The groups of [MARKED_LINE]: what the line says, its marks, and the blanks after them.
    private const val SAID = 1
    private const val LINE_MARKS = 2
    private const val BLANKS = 7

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
     * [text] with each mark as [linkOf] its number, after a space and before what must end its line ([LineEnding]); a
     * mark of no source goes with its brackets, and so does one left unfinished at the end. The marks of numbers in
     * [own], a note's own words, stay.
     */
    fun linked(text: String, own: Set<Int> = emptySet(), linkOf: (number: Int) -> String?): String {
        val whole = replaced(text, UNFINISHED) { "" }

        val placed = replaced(whole, MARKED_LINE) { line ->
            val (said, marks, blanks) = listOf(SAID, LINE_MARKS, BLANKS).map { line.groupValues[it] }
            val isOwn = own.containsAll(numbersIn(marks))
            if (isOwn) line.value else LineEnding.linked(said, marks) + blanks
        }

        return replaced(placed, RUN) { run ->
            if (own.containsAll(numbersOf(run))) {
                run.value
            } else {
                shownOf(run, placed) { if (it in own) of(it) else linkOf(it) }
            }
        }
    }

    // [text] with each match of [marked] as [shown] says, those in code left to the letter.
    private fun replaced(text: String, marked: Regex, shown: (MatchResult) -> String): String {
        val code = MarkdownCode.rangesOf(text)

        return marked.replace(text) { match ->
            if (MarkdownCode.isWithin(match.range, code)) match.value else shown(match)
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

        return space + shown
    }

    /** [text] with no mark, where a link has no place. */
    fun without(text: String): String = linked(text) { null }

    // The marks' own: an address beside one has numbers too.
    private fun numbersOf(run: MatchResult): List<Int> = ONE_MARK
        .findAll(run.groupValues[MARKS])
        .flatMap { NUMBER.findAll(it.value) }
        .map { it.value.toInt() }
        .toList()
}
