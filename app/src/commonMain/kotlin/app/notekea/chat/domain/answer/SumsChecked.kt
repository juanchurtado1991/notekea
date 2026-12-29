package app.notekea.chat.domain.answer

import app.notekea.core.domain.figures.FigureValues
import kotlin.math.abs

/**
 * The sums an answer writes out, "a + b = r" and "r (a + b)", that are right. The end of a longer expression
 * ("2 × 3 + 4 = 10"), a range ("3-5") and a time are none.
 */
internal object SumsChecked {
    // "1 200": its thousands apart, which nothing tells from two numbers side by side.
    private const val SPACED = "(?<!\\d)\\d{1,3}(?:[ \\u00a0\\u202f]\\d{3})+(?!\\d)"

    // "4500", "4,500", "1.250.000", "0.25": digits with marks between them, read by [FigureValues].
    private const val NUMBER = "(?:$SPACED|\\d+(?:[.,]\\d+)*+)"
    private const val TERMS = "$NUMBER(?:\\s*\\+\\s*$NUMBER|\\s+-\\s+$NUMBER)++"

    // Only additions before a result in brackets: "3 (2026-10-21)" is a date, not a sum.
    private const val ADDED = "$NUMBER(?:\\s*\\+\\s*$NUMBER)++"

    private val RESULT_AFTER = Regex("($TERMS)\\s*=\\s*($NUMBER)")
    private val RESULT_BEFORE = Regex("($NUMBER)\\s*\\(\\s*($ADDED)\\s*\\)")
    private val UNREAD_WITHIN = Regex(SPACED)

    // "1.2k": the number goes on in a letter.
    private val UNREAD_AFTER = Regex("^\\p{L}")
    private val TERM = Regex("([+\\-]?)\\s*($NUMBER)")

    // What a sum written at the end of a longer expression comes after: an operator ("2 × 3 + 4", "3-5 + 2").
    private val BEFORE = Regex("(?:[×*/÷·^+\\-–]|(?<!\\p{L})[xX])\\s*$")
    private const val LOOK_BACK = 40

    // A time ("9:30"), of which the sum reads one part alone.
    private val TIME_BEFORE = Regex("\\d:$")
    private val TIME_AFTER = Regex("^:\\d{1,2}(?![\\d.,]*\\d)")

    private const val CLOSE = 0.000_001

    /**
     * The results of the sums [text] writes out that are right: the numbers beside them show where they come from. So
     * are those of a sum with a number that cannot be read whole, as nothing says that it is wrong.
     */
    fun totalsIn(text: String): List<String> {
        val after = RESULT_AFTER.findAll(text).map { Triple(it.range, it.groupValues[1], it.groupValues[2]) }
        val before = RESULT_BEFORE.findAll(text).map { Triple(it.range, it.groupValues[2], it.groupValues[1]) }

        return (after + before)
            .filter { (at, terms, result) ->
                !isPartOf(text, at) && (isUnread(text, at) || isRight(terms, result))
            }
            .map { (_, _, result) -> result }
            .toList()
    }

    // Whether the numbers at [at] of [text] end an expression written before them, or its first or last is part of a
    // figure that goes on: only a whole sum is one.
    private fun isPartOf(text: String, at: IntRange): Boolean {
        val before = beforeOf(text, at)

        return BEFORE.containsMatchIn(before) ||
            TIME_BEFORE.containsMatchIn(before) ||
            TIME_AFTER.containsMatchIn(afterOf(text, at))
    }

    private fun isUnread(text: String, at: IntRange): Boolean =
        UNREAD_WITHIN.containsMatchIn(text.substring(at)) || UNREAD_AFTER.containsMatchIn(afterOf(text, at))

    private fun beforeOf(text: String, at: IntRange): String =
        text.substring((at.first - LOOK_BACK).coerceAtLeast(0), at.first)

    private fun afterOf(text: String, at: IntRange): String =
        text.substring(at.last + 1, (at.last + 1 + LOOK_BACK).coerceAtMost(text.length))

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

    private fun totalOf(terms: String, read: (String) -> Double?): Double? {
        val values = TERM
            .findAll(input = terms)
            .map { part ->
                val value = read(part.groupValues[2])
                if (part.groupValues[1] == "-") value?.unaryMinus() else value
            }.toList()

        return if (values.any { it == null }) null else values.filterNotNull().sum()
    }
}
