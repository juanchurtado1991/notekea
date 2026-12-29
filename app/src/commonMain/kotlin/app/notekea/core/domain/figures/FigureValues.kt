package app.notekea.core.domain.figures

import kotlin.math.pow

/**
 * A figure's value in English or Spanish style ("1,234.50", "1.234,50", "38,5"). One mark with exactly three digits
 * after it may be for thousands or decimals ([isTwoWay]): it is for thousands unless told otherwise, as [FigureReader]
 * tells by the rest of its text. A whole number and a fraction are one figure ("2 1/2", "2½"); a fraction with no whole
 * number is none when it is written with a bar, as "1/2" is a day or a step as well.
 */
internal object FigureValues {
    // The characters that are a fraction, as the two numbers they stand for.
    private val FRACTIONS = mapOf(
        '½' to "1/2",
        '⅓' to "1/3",
        '⅔' to "2/3",
        '¼' to "1/4",
        '¾' to "3/4",
        '⅕' to "1/5",
        '⅖' to "2/5",
        '⅗' to "3/5",
        '⅘' to "4/5",
        '⅙' to "1/6",
        '⅚' to "5/6",
        '⅐' to "1/7",
        '⅛' to "1/8",
        '⅜' to "3/8",
        '⅝' to "5/8",
        '⅞' to "7/8",
        '⅑' to "1/9",
        '⅒' to "1/10"
    )

    private val SIGNS = FRACTIONS.keys.joinToString("", "[", "]")

    // What may be inside a figure: a space of one line, plain or one no line breaks at.
    private const val SPACE = "[ \\u00a0\\u202f]"

    /** How a figure with a fraction is written, for a pattern: "2026 4/15" is a year and a day. */
    val MIXED = "(?:\\d+$SPACE?)?$SIGNS|(?<!\\d)\\d{1,3} [1-9]\\d?/[1-9]\\d?(?![\\d/])"

    private const val MARKS = ".,"

    // A minus is one with nothing of a word or a number before it: "3-5" and "covid-19" write none.
    private const val MINUS = "[-−]"
    private const val APART = "(?<![\\p{L}\\p{N})\\]%])"
    private val FIGURE = Regex(
        "(?:$APART($MINUS))?(?:(\\p{Sc})$SPACE?($MINUS)?)?($MIXED|\\d[\\d.,]*)(?:$SPACE?(\\p{Sc}|%)(?!\\d))?"
    )

    private val WITH_FRACTION = Regex("(?:(\\d+)$SPACE?)?(?:(\\d+)/(\\d+)|($SIGNS))")
    private val PLAIN = Regex("\\d[\\d.,]*")

    fun allIn(text: String): List<Double> = writtenIn(text = text).mapNotNull {
        valueOf(it)
    }

    /** Every figure in [text] as written, without a sentence-ending point or comma. */
    fun writtenIn(text: String): List<String> = partsIn(text).map { it.written }

    /** Every figure in [text] with the sign and the unit beside it. */
    fun partsIn(text: String): List<FigurePart> = FIGURE
        .findAll(input = text)
        .flatMap { figure ->
            val part = partOf(figure)

            // "3 10/2" is no whole number and a part of one: each number is its own.
            if (part != null) sequenceOf(part) else numbersIn(figure)
        }.toList()

    /** The figure [text] is, with nothing else but its sign and its unit; null when it says more. */
    fun wholePartOf(text: String): FigurePart? = FIGURE.matchEntire(text.trim())?.let { partOf(it) }

    private fun partOf(figure: MatchResult): FigurePart? {
        val (minus, before, minusAfter, found, after) = figure.destructured
        if (!PLAIN.matches(found) && mixedOf(found) == null) return null

        val written = found.trimEnd('.', ',')
        val dropped = if (after.isEmpty()) found.length - written.length else 0

        return FigurePart(
            written,
            isNegative = (minus + minusAfter).isNotEmpty(),
            range = figure.range.first..figure.range.last - dropped,
            unit = before.ifEmpty { after }.ifEmpty { null }
        )
    }

    private fun numbersIn(figure: MatchResult): Sequence<FigurePart> = PLAIN.findAll(figure.value).map { number ->
        val start = figure.range.first + number.range.first
        val written = number.value.trimEnd('.', ',')
        FigurePart(written, false, start until start + written.length, null)
    }

    fun firstIn(text: String): Double? = writtenIn(text).firstOrNull()?.let { valueOf(it) }

    /** What [written] is worth, [decimal] the mark for decimals where it is written, null when nothing tells. */
    fun valueOf(written: String, decimal: Char? = null): Double? = plainOf(written, decimal).toDoubleOrNull()

    /** What [written] is worth with its mark, whichever it is, taken for decimals. */
    fun decimalValueOf(written: String): Double? = valueOf(written, written.firstOrNull { it in MARKS })

    /** Everything [written] may be worth: "1.234" is 1234 or 1.234. */
    fun readingsOf(written: String): List<Double> = listOf(valueOf(written), decimalValueOf(written))
        .filterNotNull()
        .distinct()

    fun readingsIn(text: String): List<Double> = writtenIn(text).flatMap { readingsOf(it) }

    /** Whether the one mark of [written] may be for thousands or for decimals, as that of "1.234". */
    fun isTwoWay(written: String): Boolean {
        val parts = written.split(*MARK_CHARS)
        return parts.size == 2 && isGrouped(parts)
    }

    /** The mark the [figures] of one text write decimals with; null when none of them shows it, or two differ. */
    fun decimalMarkOf(figures: List<String>): Char? = figures
        .mapNotNull { decimalMarkOf(it) }
        .distinct()
        .singleOrNull()

    // "1.234,50" and "38,5" show it, "1.234.567" by the mark it groups with; "1.234", "12.03.2026" and "12" do not.
    private fun decimalMarkOf(written: String): Char? {
        val marks = written.filter { it in MARKS }
        val parts = written.split(*MARK_CHARS)

        return when {
            marks.isEmpty() || isTwoWay(written) -> null
            marks.toSet().size > 1 -> marks.last()
            marks.length == 1 -> marks.first()
            isGrouped(parts) -> otherOf(marks.first())
            else -> null
        }
    }

    private fun otherOf(mark: Char): Char = MARKS.first { it != mark }

    // "2 1/2" and "2½" are 2.5, "½" is 0.5; null for a figure with no fraction, or with one that is not less than one.
    private fun mixedOf(written: String): Double? {
        val (whole, over, under, sign) = WITH_FRACTION.matchEntire(written.trim())?.destructured ?: return null
        val parts = sign.firstOrNull()?.let { FRACTIONS.getValue(it).split('/') } ?: listOf(over, under)
        val (part, all) = parts.map { it.toDouble() }
        val isAlone = whole.isEmpty() && sign.isEmpty()

        return (whole.ifEmpty { "0" }.toDouble() + part / all).takeUnless { isAlone || part >= all }
    }

    /** [written] as a number is written in code, by the [decimal] mark [valueOf] takes: "1234.5" for "1.234,50". */
    fun plainOf(written: String, decimal: Char? = null): String {
        mixedOf(written)?.let { return it.toString() }

        val figure = written.trimEnd('.', ',')
        val marks = figure.filter { it in MARKS }.toSet()

        return when (marks.size) {
            0 -> figure
            1 -> separated(figure, marks.single(), decimal)
            else -> grouped(figure, otherOf(figure.last { it in MARKS }))
        }
    }

    // One kind of mark: groups of three after it are thousands ("12,000", "2.500", "1.234.567"), unless it is the
    // [decimal] one; else it is the decimal mark ("38,5", "2.75", "0.125").
    private fun separated(figure: String, mark: Char, decimal: Char?): String {
        val parts = figure.split(mark)
        val isDecimal = !isGrouped(parts) || (parts.size == 2 && mark == decimal)
        return parts.joinToString(if (isDecimal) "." else "")
    }

    private fun grouped(figure: String, grouping: Char): String = figure
        .replace(grouping.toString(), "")
        .replace(otherOf(grouping), '.')

    // One to three digits that do not open with a zero, and groups of three after them.
    private fun isGrouped(parts: List<String>): Boolean {
        val first = parts.first()

        return first.length in 1..THOUSANDS &&
            !first.startsWith("0") &&
            parts.drop(n = 1).all { it.length == THOUSANDS }
    }

    fun isSame(one: Double, other: Double): Boolean = kotlin.math.abs(one - other) < EPSILON

    /** Whether [written] is one of [values], whichever way it is read. */
    fun isAmong(written: String, values: List<Double>): Boolean =
        readingsOf(written).any { said -> values.any { isSame(it, said) } }

    /** Whether [written] is [value] rounded to the decimals it is written with: "67" of 66.67, "38,5" of 38.46. */
    fun isRounded(value: Double, written: String): Boolean = readingsOf(written).any { said ->
        val isWhole = said == kotlin.math.floor(said)
        val decimals = if (isWhole) 0 else written.length - 1 - written.indexOfLast { !it.isDigit() }
        val half = HALF / 10.0.pow(decimals)

        kotlin.math.abs(value - said) <= half + EPSILON
    }

    private val MARK_CHARS = MARKS.toCharArray()
    private const val HALF = 0.5
    private const val THOUSANDS = 3
    private const val EPSILON = 1e-9
}
