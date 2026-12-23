package app.notekea.chat.domain.answer

import kotlin.math.abs
import kotlin.math.round

/**
 * The sums an answer writes out, done again: a small model adds badly even when it shows the numbers. "a + b = r" and
 * "r (a + b)" get the right r, a right one left as written ("4,500 + 300 = 4,800"); a sum that ends a longer
 * expression ("2 × 3 + 4 = 10") is left as it is, and so is a range ("3-5"), a minus written without spaces.
 */
internal object SumsChecked {
    // "4500", "4,500", "1.250.000", "0.25": digits with marks between them, read by [valueOf].
    private const val NUMBER = "\\d+(?:[.,]\\d+)*+"
    private const val TERMS = "$NUMBER(?:\\s*\\+\\s*$NUMBER|\\s+-\\s+$NUMBER)++"

    // Only additions before a result in brackets: "3 (2026-10-21)" is a date, not a sum.
    private const val ADDED = "$NUMBER(?:\\s*\\+\\s*$NUMBER)++"

    private val RESULT_AFTER = Regex("($TERMS)(\\s*=\\s*)($NUMBER)")
    private val RESULT_BEFORE = Regex("($NUMBER)(\\s*\\(\\s*)($ADDED)(\\s*\\))")
    private val TERM = Regex("([+\\-]?)\\s*($NUMBER)")

    // What a sum written at the end of a longer expression comes after: an operator ("2 × 3 + 4", "3-5 + 2").
    private val BEFORE = Regex("(?:[×*/÷·^+\\-–]|(?<!\\p{L})[xX])\\s*$")
    private const val LOOK_BACK = 8

    // Between the hours and the minutes of a time or a length ("9:30", "2 h 15"), of which the sum reads one alone.
    private const val HOURS = "(?::|[ \\t]?(?:h|hr|hrs)[ \\t]?)"
    private val PART_BEFORE = Regex("\\d$HOURS$")
    private val PART_AFTER = Regex("^$HOURS\\d{1,2}(?![\\d.,]*\\d)")

    // Groups of three after a mark are thousands ("4,500", "1.250.000"), in English or Spanish; never after a 0.
    private val THOUSANDS = Regex("^[1-9]\\d{0,2}(?:[.,]\\d{3})+$")
    private const val MARKS = ".,"
    private val EVERY_MARK = MARKS.toSet()
    private const val CLOSE = 0.000_001
    private const val DECIMALS = 1_000_000.0

    fun corrected(text: String): String {
        val after = RESULT_AFTER.replace(text) { match ->
            val (terms, equals, result) = match.destructured
            val right = rightResult(terms, result)
            val isPart = isPartOf(text, match.range)
            if (isPart) match.value else "$terms$equals$right"
        }

        return RESULT_BEFORE.replace(after) { match ->
            val (result, open, terms, close) = match.destructured
            val right = rightResult(terms, result)
            val isPart = isPartOf(after, match.range)
            if (isPart) match.value else "$right$open$terms$close"
        }
    }

    // Whether the numbers at [at] of [text] end an expression written before them, or its first or last is part of a
    // figure that goes on: only a whole sum is done again.
    private fun isPartOf(text: String, at: IntRange): Boolean {
        val start = (at.first - LOOK_BACK).coerceAtLeast(0)
        val before = text.substring(start, at.first)

        return BEFORE.containsMatchIn(before) ||
            PART_BEFORE.containsMatchIn(before) ||
            PART_AFTER.containsMatchIn(text.substring(at.last + 1))
    }

    // The result as it was written when it is right, or when a number cannot be read; else the sum done again.
    // Review 2026-12-11: "1.250 + 0.750 = 2" was read in thousands and became 2000. A mark a number of the sum can
    // only use as a decimal ("0.750") is one in the whole sum, and a sum right with its marks as decimals is right.
    private fun rightResult(terms: String, written: String): String {
        val numbers = TERM
            .findAll(input = terms)
            .map {
                it.groupValues[2]
            }.toList() + written

        val decimalMarks = decimalMarksOf(numbers)
        val total = totalOf(terms, decimalMarks) ?: return written
        val given = valueOf(written, decimalMarks) ?: return written
        val isRight = isSame(total, given) || isRightIn(terms, written, EVERY_MARK)
        return if (isRight) written else writtenOf(total)
    }

    private fun isRightIn(terms: String, written: String, decimalMarks: Set<Char>): Boolean {
        val total = totalOf(terms, decimalMarks) ?: return false
        val given = valueOf(written, decimalMarks) ?: return false
        return isSame(total, given)
    }

    private fun isSame(total: Double, given: Double): Boolean = abs(x = total - given) < CLOSE

    // The marks [numbers] use as decimals: one mark not before a group of three, or after a 0 ("2.5", "0.750").
    private fun decimalMarksOf(numbers: List<String>): Set<Char> = numbers
        .filter { isDecimal(it) }
        .mapNotNull { number ->
            number.firstOrNull {
                it in MARKS
            }
        }.toSet()

    private fun isDecimal(number: String): Boolean {
        val hasOneMark = number.count {
            it in MARKS
        } == 1

        return hasOneMark && !THOUSANDS.matches(number)
    }

    private fun totalOf(terms: String, decimalMarks: Set<Char>): Double? {
        val values = TERM
            .findAll(input = terms)
            .map { part ->
                val value = valueOf(
                    part.groupValues[2],
                    decimalMarks
                )

                if (part.groupValues[1] == "-") value?.unaryMinus() else value
            }.toList()

        return if (values.any { it == null }) null else values.filterNotNull().sum()
    }

    private fun valueOf(number: String, decimalMarks: Set<Char>): Double? {
        val mark = number.firstOrNull {
            it in MARKS
        }

        val isThousands = THOUSANDS.matches(number) && mark !in decimalMarks

        val plain = if (isThousands) {
            number.filter { it.isDigit() }
        } else {
            number.replace(',', '.')
        }

        return plain.toDoubleOrNull()
    }

    // 304 for a whole total, 0.3 for 0.1 + 0.2: never the double's own tail of digits.
    private fun writtenOf(total: Double): String {
        val rounded = round(x = total * DECIMALS) / DECIMALS
        val whole = rounded.toLong()
        return if (rounded == whole.toDouble()) whole.toString() else rounded.toString()
    }
}
