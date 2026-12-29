package app.notekea.chat.domain.answer

import app.notekea.core.domain.figures.FigureValues
import kotlin.math.abs
import kotlin.math.round

/**
 * The sums an answer writes out, done again: a small model adds badly even when it shows the numbers. "a + b = r" and
 * "r (a + b)" get the right r, a right one left as written ("4,500 + 300 = 4,800"); a sum that ends a longer
 * expression ("2 × 3 + 4 = 10") is left as it is, and so is a range ("3-5"), a minus written without spaces, and a sum
 * written as a quantity of two units ("2 h 15 + 45 = 3 h", "45 + 30 = 1 h 15"). A unit after the result alone shows no
 * second one, so "90 + 30 = 2 h" is done again as "480 euros" is.
 */
internal object SumsChecked {
    // "4500", "4,500", "1.250.000", "0.25": digits with marks between them, read by [FigureValues].
    private const val NUMBER = "\\d+(?:[.,]\\d+)*+"
    private const val TERMS = "$NUMBER(?:\\s*\\+\\s*$NUMBER|\\s+-\\s+$NUMBER)++"

    // Only additions before a result in brackets: "3 (2026-10-21)" is a date, not a sum.
    private const val ADDED = "$NUMBER(?:\\s*\\+\\s*$NUMBER)++"

    private val RESULT_AFTER = Regex("($TERMS)(\\s*=\\s*)($NUMBER)")
    private val RESULT_BEFORE = Regex("($NUMBER)(\\s*\\(\\s*)($ADDED)(\\s*\\))")
    private val TERM = Regex("([+\\-]?)\\s*($NUMBER)")

    // What a sum written at the end of a longer expression comes after: an operator ("2 × 3 + 4", "3-5 + 2").
    private val BEFORE = Regex("(?:[×*/÷·^+\\-–]|(?<!\\p{L})[xX])\\s*$")
    private const val LOOK_BACK = 40

    // A time ("9:30"), of which the sum reads one part alone.
    private val TIME_BEFORE = Regex("\\d:$")
    private val TIME_AFTER = Regex("^:\\d{1,2}(?![\\d.,]*\\d)")

    // A number and its unit just before a sum ("2 horas 15 + 45", "2 hours and 15 + 45"), and the unit of its result
    // with the number that goes on after it ("= 3 horas", "= 1 h 15").
    private const val GAP = "[^\\S\\n]"
    private val COUNT_BEFORE = Regex("(?<![\\d.,])($NUMBER)$GAP?(\\p{L}+)\\.?$GAP?(?:\\p{L}+$GAP)?$")
    private val UNIT_AFTER = Regex("^$GAP?(\\p{L}+)\\.?(?:$GAP?(?:\\p{L}+$GAP)?($NUMBER))?")
    private const val FEWEST_IN_UNIT = 2.0

    private const val CLOSE = 0.000_001
    private const val DECIMALS = 1_000_000.0

    fun corrected(text: String): String {
        val after = RESULT_AFTER.replace(text) { match ->
            val (terms, equals, result) = match.destructured
            val right = rightResult(terms, result)
            val isPart = isPartOf(text, match.range) || isOfTwoParts(text, match.range, terms, result)
            if (isPart) match.value else "$terms$equals$right"
        }

        return RESULT_BEFORE.replace(after) { match ->
            val (result, open, terms, close) = match.destructured
            val right = rightResult(terms, result)
            val isPart = isPartOf(after, match.range) || isEndOfTwoParts(after, match.range, terms, result)
            if (isPart) match.value else "$right$open$terms$close"
        }
    }

    /** The results of the sums [text] writes out that are right: the numbers beside them show where they come from. */
    fun totalsIn(text: String): List<String> {
        val after = RESULT_AFTER.findAll(text).map { Triple(it.range, it.groupValues[1], it.groupValues[3]) }
        val before = RESULT_BEFORE.findAll(text).map { Triple(it.range, it.groupValues[3], it.groupValues[1]) }

        return (after + before)
            .filter { (at, terms, result) -> !isPartOf(text, at) && isRight(terms, result) }
            .map { (_, _, result) -> result }
            .toList()
    }

    // Whether the numbers at [at] of [text] end an expression written before them, or its first or last is part of a
    // figure that goes on: only a whole sum is done again.
    private fun isPartOf(text: String, at: IntRange): Boolean {
        val before = beforeOf(text, at)

        return BEFORE.containsMatchIn(before) ||
            TIME_BEFORE.containsMatchIn(before) ||
            TIME_AFTER.containsMatchIn(afterOf(text, at))
    }

    private fun beforeOf(text: String, at: IntRange): String =
        text.substring((at.first - LOOK_BACK).coerceAtLeast(0), at.first)

    private fun afterOf(text: String, at: IntRange): String =
        text.substring(at.last + 1, (at.last + 1 + LOOK_BACK).coerceAtMost(text.length))

    // Whether the sum is written as one of quantities of two units, in any language: the number before it and its
    // result carry the same one ("2 horas 15 + 45 = 3 horas"), or a number of a unit comes before it or goes on after its
    // result, and it is right with some whole number of the small in the large ("45 + 30 = 1 h 15").
    private fun isOfTwoParts(
        text: String,
        at: IntRange,
        terms: String,
        written: String
    ): Boolean {
        val count = COUNT_BEFORE.find(beforeOf(text, at))?.groupValues
        val unit = UNIT_AFTER.find(afterOf(text, at))?.groupValues
        val isSameUnit =
            count != null &&
                unit != null &&
                isSameWord(count[2], unit[1])
        val rest = unit?.get(2)?.ifEmpty { null }
        val isOfTwo = count != null || rest != null

        return isSameUnit || (isOfTwo && isRightInUnits(terms, written, count?.get(1), rest))
    }

    // Whether the result before a sum in brackets may end a quantity of two units, "1 h 15 (45 + 30)": the sum is right
    // with some whole number of the small in the large, more than the result. "2 libros suman 45 (20 + 15)" is not.
    // "2 libros suman 5 (20 + 15)" stays wrong: it reads as "1 hora y 15 (45 + 30)" does, which must not become 75.
    private fun isEndOfTwoParts(
        text: String,
        at: IntRange,
        terms: String,
        written: String
    ): Boolean {
        val count = COUNT_BEFORE.find(beforeOf(text, at))?.groupValues?.get(1) ?: return false
        val decimal = FigureValues.decimalMarkOf(numbersOf(terms) + written)
        val total = totalOf(terms, decimal) ?: return false
        val result = FigureValues.valueOf(written, decimal) ?: return false
        val large = FigureValues.valueOf(count, decimal) ?: return false
        val inLarge = (total - result) / large
        return isUnit(inLarge) && result < inLarge
    }

    // One the start of the other, as a unit is of its plural: "hora" and "horas", "Stunde" and "Stunden".
    private fun isSameWord(one: String, other: String): Boolean =
        one.startsWith(other, true) || other.startsWith(one, true)

    private fun isRightInUnits(
        terms: String,
        written: String,
        count: String?,
        rest: String?
    ): Boolean {
        val numbers = numbersOf(terms)
        val decimal = FigureValues.decimalMarkOf(numbers + written)
        val total = totalOf(terms, decimal) ?: return false
        val result = FigureValues.valueOf(written, decimal) ?: return false
        val first = FigureValues.valueOf(numbers.first(), decimal) ?: return false
        val large = count?.let { FigureValues.valueOf(it, decimal) } ?: 0.0
        val small = rest?.let { FigureValues.valueOf(it, decimal) } ?: 0.0

        // How many of the small unit the large one holds, the result written in the large or in the small one.
        val inLarge = (total - small) / (result - large)
        val inSmall = (result - total) / large
        val isLarge =
            isUnit(inLarge) &&
                small < inLarge &&
                (count == null || first < inLarge)

        return isLarge || (isUnit(inSmall) && first < inSmall)
    }

    private fun isUnit(size: Double): Boolean = size >= FEWEST_IN_UNIT && isSame(size, round(x = size))

    // The result as it was written when it is right, or when a number cannot be read; else the sum done again.
    // Review 2026-12-11: "1.250 + 0.750 = 2" was read in thousands and became 2000. A mark a number of the sum can
    // only use as a decimal ("0.750") is one in the whole sum, and a sum right with its marks as decimals is right.
    private fun rightResult(terms: String, written: String): String {
        val decimal = FigureValues.decimalMarkOf(numbersOf(terms) + written)
        val total = totalOf(terms, decimal) ?: return written
        val isRead = FigureValues.valueOf(written, decimal) != null
        return if (isRead && !isRight(terms, written)) writtenOf(total) else written
    }

    private fun isRight(terms: String, written: String): Boolean {
        val decimal = FigureValues.decimalMarkOf(numbersOf(terms) + written)

        return isRightIn(terms, written) { FigureValues.valueOf(it, decimal) } ||
            isRightIn(terms, written, FigureValues::decimalValueOf)
    }

    private fun numbersOf(terms: String): List<String> = TERM
        .findAll(input = terms)
        .map { it.groupValues[2] }
        .toList()

    private fun isRightIn(terms: String, written: String, read: (String) -> Double?): Boolean {
        val total = totalOf(terms, read) ?: return false
        val given = read(written) ?: return false
        return isSame(total, given)
    }

    private fun isSame(total: Double, given: Double): Boolean = abs(x = total - given) < CLOSE

    private fun totalOf(terms: String, decimal: Char?): Double? = totalOf(terms) { FigureValues.valueOf(it, decimal) }

    private fun totalOf(terms: String, read: (String) -> Double?): Double? {
        val values = TERM
            .findAll(input = terms)
            .map { part ->
                val value = read(part.groupValues[2])
                if (part.groupValues[1] == "-") value?.unaryMinus() else value
            }.toList()

        return if (values.any { it == null }) null else values.filterNotNull().sum()
    }

    // 304 for a whole total, 0.3 for 0.1 + 0.2: never the double's own tail of digits.
    private fun writtenOf(total: Double): String {
        val rounded = round(x = total * DECIMALS) / DECIMALS
        val whole = rounded.toLong()
        return if (rounded == whole.toDouble()) whole.toString() else rounded.toString()
    }
}
