package app.notekea.core.domain.figures

import kotlin.math.pow

/** A mark with three digits after it is for thousands unless told otherwise; a bare "1/2" is not a figure. */
internal object FigureValues {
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

    private const val SPACE = "[ \\u00a0\\u202f]"

    val MIXED = "(?:\\d+$SPACE?)?$SIGNS|(?<!\\d)\\d{1,3} [1-9]\\d?/[1-9]\\d?(?![\\d/])"

    private const val MARKS = ".,"

    // A minus counts only with no word or number before it: "3-5" and "covid-19" have none.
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

    fun writtenIn(text: String): List<String> = partsIn(text).map { it.written }

    fun partsIn(text: String): List<FigurePart> = FIGURE
        .findAll(input = text)
        .flatMap { figure ->
            val part = partOf(figure)

            if (part != null) sequenceOf(part) else numbersIn(figure)
        }.toList()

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

    fun valueOf(written: String, decimal: Char? = null): Double? = plainOf(written, decimal).toDoubleOrNull()

    fun decimalValueOf(written: String): Double? = valueOf(written, written.firstOrNull { it in MARKS })

    fun readingsOf(written: String): List<Double> = listOf(valueOf(written), decimalValueOf(written))
        .filterNotNull()
        .distinct()

    fun readingsIn(text: String): List<Double> = writtenIn(text).flatMap { readingsOf(it) }

    fun isTwoWay(written: String): Boolean {
        val parts = written.split(*MARK_CHARS)
        return parts.size == 2 && isGrouped(parts)
    }

    fun decimalMarkOf(figures: List<String>): Char? = figures
        .mapNotNull { decimalMarkOf(it) }
        .distinct()
        .singleOrNull()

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

    private fun mixedOf(written: String): Double? {
        val (whole, over, under, sign) = WITH_FRACTION.matchEntire(written.trim())?.destructured ?: return null
        val parts = sign.firstOrNull()?.let { FRACTIONS.getValue(it).split('/') } ?: listOf(over, under)
        val (part, all) = parts.map { it.toDouble() }
        val isAlone = whole.isEmpty() && sign.isEmpty()

        return (whole.ifEmpty { "0" }.toDouble() + part / all).takeUnless { isAlone || part >= all }
    }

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

    private fun separated(figure: String, mark: Char, decimal: Char?): String {
        val parts = figure.split(mark)
        val isDecimal = !isGrouped(parts) || (parts.size == 2 && mark == decimal)
        return parts.joinToString(if (isDecimal) "." else "")
    }

    private fun grouped(figure: String, grouping: Char): String = figure
        .replace(grouping.toString(), "")
        .replace(otherOf(grouping), '.')

    private fun isGrouped(parts: List<String>): Boolean {
        val first = parts.first()

        return first.length in 1..THOUSANDS &&
            !first.startsWith("0") &&
            parts.drop(n = 1).all { it.length == THOUSANDS }
    }

    fun isSame(one: Double, other: Double): Boolean = kotlin.math.abs(one - other) < EPSILON

    fun isAmong(written: String, values: List<Double>): Boolean =
        readingsOf(written).any { said -> values.any { isSame(it, said) } }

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
