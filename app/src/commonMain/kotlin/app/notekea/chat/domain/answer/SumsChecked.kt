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
    private const val NUMBER = "\\d+(?:[.,]\\d+)*"
    private const val TERMS = "$NUMBER(?:\\s*\\+\\s*$NUMBER|\\s+-\\s+$NUMBER)+"

    // Only additions before a result in brackets: "3 (2026-10-21)" is a date, not a sum.
    private const val ADDED = "$NUMBER(?:\\s*\\+\\s*$NUMBER)+"

    private val RESULT_AFTER = Regex(pattern = "($TERMS)(\\s*=\\s*)($NUMBER)")
    private val RESULT_BEFORE = Regex(pattern = "($NUMBER)(\\s*\\(\\s*)($ADDED)(\\s*\\))")
    private val TERM = Regex(pattern = "([+\\-]?)\\s*($NUMBER)")

    // What a sum written at the end of a longer expression comes after: an operator ("2 × 3 + 4", "3-5 + 2").
    private val BEFORE = Regex(pattern = "(?:[×*/÷·^+\\-–]|(?<!\\p{L})[xX])\\s*$")
    private const val LOOK_BACK = 8

    // Groups of three after a mark are thousands ("4,500", "1.250.000"), in English or Spanish.
    private val THOUSANDS = Regex(pattern = "^\\d{1,3}(?:[.,]\\d{3})+$")
    private const val CLOSE = 0.000_001
    private const val DECIMALS = 1_000_000.0

    fun corrected(text: String): String {
        val after = RESULT_AFTER.replace(input = text) { match ->
            val (terms, equals, result) = match.destructured
            val right = rightResult(terms = terms, written = result)
            val isPart = isPartOf(text = text, at = match.range.first)
            if (isPart) match.value else "$terms$equals$right"
        }

        return RESULT_BEFORE.replace(input = after) { match ->
            val (result, open, terms, close) = match.destructured
            val right = rightResult(terms = terms, written = result)
            val isPart = isPartOf(text = after, at = match.range.first)
            if (isPart) match.value else "$right$open$terms$close"
        }
    }

    // Whether the numbers at [at] of [text] end an expression written before them: only a whole sum is done again.
    private fun isPartOf(text: String, at: Int): Boolean {
        val start = (at - LOOK_BACK).coerceAtLeast(minimumValue = 0)
        return BEFORE.containsMatchIn(input = text.substring(startIndex = start, endIndex = at))
    }

    // The result as it was written when it is right, or when a number cannot be read; else the sum done again.
    private fun rightResult(terms: String, written: String): String {
        val total = totalOf(terms = terms) ?: return written
        val given = valueOf(number = written) ?: return written
        return if (abs(x = total - given) < CLOSE) written else writtenOf(total = total)
    }

    private fun totalOf(terms: String): Double? {
        val values = TERM
            .findAll(input = terms)
            .map { part ->
                val value = valueOf(number = part.groupValues[2])
                if (part.groupValues[1] == "-") value?.unaryMinus() else value
            }
            .toList()

        return if (values.any { it == null }) null else values.filterNotNull().sum()
    }

    private fun valueOf(number: String): Double? {
        val plain = if (THOUSANDS.matches(input = number)) {
            number.filter { it.isDigit() }
        } else {
            number.replace(oldChar = ',', newChar = '.')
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
