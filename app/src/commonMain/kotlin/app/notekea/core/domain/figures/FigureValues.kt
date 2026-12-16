package app.notekea.core.domain.figures

import kotlin.math.pow

/**
 * The value of a figure as notes write it, in English or Spanish style: "1,234.50", "1.234,50", "€ 120", "38,5".
 * A comma or a point followed by exactly three digits groups thousands (2.500 €, 12,000); else it marks decimals.
 */
internal object FigureValues {
    private val FIGURE = Regex(pattern = "\\d[\\d.,]*")

    /** Every figure [text] writes, as values: what a line of a note holds. */
    fun allIn(text: String): List<Double> = writtenIn(text = text).mapNotNull {
        valueOf(written = it)
    }

    /** Every figure [text] writes, as it writes it, without the point or comma that ends a sentence after it. */
    fun writtenIn(text: String): List<String> = FIGURE
        .findAll(input = text)
        .map { it.value.trimEnd('.', ',') }
        .toList()

    /** The first figure [text] writes; null when it writes none. */
    fun firstIn(text: String): Double? = FIGURE
        .find(input = text)
        ?.let { valueOf(written = it.value) }

    fun valueOf(written: String): Double? {
        val figure = written.trimEnd('.', ',')
        val lastComma = figure.lastIndexOf(char = ',')
        val lastPoint = figure.lastIndexOf(char = '.')

        val plain = when {
            lastComma >= 0 && lastPoint >= 0 -> {
                val decimal = if (lastComma > lastPoint) ',' else '.'
                val grouping = if (decimal == ',') '.' else ','

                figure.replace(
                    oldValue = grouping.toString(),
                    newValue = ""
                ).replace(decimal, '.')
            }

            lastComma >= 0 -> {
                separated(figure = figure, mark = ',')
            }

            lastPoint >= 0 -> {
                separated(figure = figure, mark = '.')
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
                !first.startsWith(prefix = "0") &&
                parts.drop(n = 1).all { it.length == THOUSANDS }

        val joint = if (isGrouped) "" else "."

        return parts.joinToString(separator = joint)
    }

    /** Whether [one] and [other] are the same value, as a figure and its copy are. */
    fun isSame(one: Double, other: Double): Boolean = kotlin.math.abs(one - other) < EPSILON

    /** Whether [written] is [value] rounded to the decimals it is written with: "67" of 66.67, "38,5" of 38.46. */
    fun isRounded(value: Double, written: String): Boolean {
        val said = valueOf(written = written) ?: return false
        val isWhole = said == kotlin.math.floor(said)

        val decimals = if (isWhole) {
            0
        } else {
            written.length - 1 - written.indexOfLast {
                !it.isDigit()
            }
        }

        val half = HALF / 10.0.pow(n = decimals)

        return kotlin.math.abs(value - said) <= half + EPSILON
    }

    private const val HALF = 0.5
    private const val THOUSANDS = 3
    private const val EPSILON = 1e-9
}
