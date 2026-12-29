package app.notekea.core.domain.figures

import kotlin.math.pow

/**
 * A figure's value in English or Spanish style ("1,234.50", "1.234,50", "38,5"): a separator followed by exactly three
 * digits groups thousands, else it marks decimals. A whole number and a fraction are one figure ("2 1/2", "2½"); a
 * fraction with no whole number is none when it is written with a bar, as "1/2" is a day or a step as well.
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

    /** How a figure with a fraction is written, for a pattern. */
    val MIXED = "(?:\\d+\\s?)?$SIGNS|\\d+ [1-9]\\d?/[1-9]\\d?(?![\\d/])"

    private val FIGURE = Regex("$MIXED|\\d[\\d.,]*")
    private val WITH_FRACTION = Regex("(?:(\\d+)\\s*)?(?:(\\d+)/(\\d+)|($SIGNS))")
    private val PLAIN = Regex("\\d[\\d.,]*")

    fun allIn(text: String): List<Double> = writtenIn(text = text).mapNotNull {
        valueOf(it)
    }

    /** Every figure in [text] as written, without a sentence-ending point or comma. */
    fun writtenIn(text: String): List<String> = FIGURE
        .findAll(input = text)
        .flatMap { figure ->
            // "3 10/2" is no whole number and a part of one: each number is its own.
            val isWhole = PLAIN.matches(figure.value) || mixedOf(figure.value) != null
            if (isWhole) sequenceOf(figure.value) else PLAIN.findAll(figure.value).map { it.value }
        }.map { it.trimEnd('.', ',') }
        .toList()

    fun firstIn(text: String): Double? = writtenIn(text).firstOrNull()?.let { valueOf(it) }

    fun valueOf(written: String): Double? = mixedOf(written) ?: plainOf(written)

    // "2 1/2" and "2½" are 2.5, "½" is 0.5; null for a figure with no fraction, or with one that is not less than one.
    private fun mixedOf(written: String): Double? {
        val (whole, over, under, sign) = WITH_FRACTION.matchEntire(written.trim())?.destructured ?: return null
        val parts = sign.firstOrNull()?.let { FRACTIONS.getValue(it).split('/') } ?: listOf(over, under)
        val (part, all) = parts.map { it.toDouble() }
        val isAlone = whole.isEmpty() && sign.isEmpty()

        return (whole.ifEmpty { "0" }.toDouble() + part / all).takeUnless { isAlone || part >= all }
    }

    private fun plainOf(written: String): Double? {
        val figure = written.trimEnd('.', ',')
        val lastComma = figure.lastIndexOf(',')
        val lastPoint = figure.lastIndexOf('.')

        val plain = when {
            lastComma >= 0 && lastPoint >= 0 -> {
                val decimal = if (lastComma > lastPoint) ',' else '.'
                val grouping = if (decimal == ',') '.' else ','

                figure
                    .replace(
                        oldValue = grouping.toString(),
                        newValue = ""
                    ).replace(decimal, '.')
            }

            lastComma >= 0 -> {
                separated(figure, ',')
            }

            lastPoint >= 0 -> {
                separated(figure, '.')
            }

            else -> {
                figure
            }
        }

        return plain.toDoubleOrNull()
    }

    // One kind of mark: groups of three after it are thousands ("12,000", "2.500", "1.234.567") when one to three
    // digits that do not open with a zero come before them; else it is the decimal mark ("38,5", "2.75", "0.125").
    private fun separated(figure: String, mark: Char): String {
        val parts = figure.split(mark)
        val first = parts.first()

        val isGrouped =
            first.length in 1..THOUSANDS &&
                !first.startsWith("0") &&
                parts.drop(n = 1).all { it.length == THOUSANDS }

        val joint = if (isGrouped) "" else "."

        return parts.joinToString(joint)
    }

    fun isSame(one: Double, other: Double): Boolean = kotlin.math.abs(one - other) < EPSILON

    /** Whether [written] is [value] rounded to the decimals it is written with: "67" of 66.67, "38,5" of 38.46. */
    fun isRounded(value: Double, written: String): Boolean {
        val said = valueOf(written) ?: return false
        val isWhole = said == kotlin.math.floor(said)

        val decimals = if (isWhole) {
            0
        } else {
            written.length - 1 - written.indexOfLast {
                !it.isDigit()
            }
        }

        val half = HALF / 10.0.pow(decimals)

        return kotlin.math.abs(value - said) <= half + EPSILON
    }

    private const val HALF = 0.5
    private const val THOUSANDS = 3
    private const val EPSILON = 1e-9
}
