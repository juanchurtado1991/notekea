package app.notekea.feature.chat.domain.answer

import app.notekea.core.common.figures.FigureValues
import kotlin.math.abs

internal object SumsChecked {
    private const val SPACED = "(?<!\\d)\\d{1,3}(?:[ \\u00a0\\u202f]\\d{3})+(?!\\d)"

    private const val NUMBER = "(?:$SPACED|\\d+(?:[.,]\\d+)*+)"
    private const val TERMS = "$NUMBER(?:\\s*\\+\\s*$NUMBER|\\s+-\\s+$NUMBER)++"

    private const val ADDED = "$NUMBER(?:\\s*\\+\\s*$NUMBER)++"

    private val RESULT_AFTER = Regex("($TERMS)\\s*=\\s*($NUMBER)")
    private val RESULT_BEFORE = Regex("($NUMBER)\\s*\\(\\s*($ADDED)\\s*\\)")
    private val UNREAD_WITHIN = Regex(SPACED)

    private val UNREAD_AFTER = Regex("^\\p{L}")
    private val TERM = Regex("([+\\-]?)\\s*($NUMBER)")

    private val BEFORE = Regex("(?:[×*/÷·^+\\-–]|(?<!\\p{L})[xX])\\s*$")
    private const val LOOK_BACK = 40

    private val TIME_BEFORE = Regex("\\d:$")
    private val TIME_AFTER = Regex("^:\\d{1,2}(?![\\d.,]*\\d)")

    private const val CLOSE = 0.000_001

    /** A sum with a number that cannot be read counts too, as nothing says it is wrong. */
    fun totalsIn(text: String): List<String> {
        val after = RESULT_AFTER.findAll(text).map { Triple(it.range, it.groupValues[1], it.groupValues[2]) }
        val before = RESULT_BEFORE.findAll(text).map { Triple(it.range, it.groupValues[2], it.groupValues[1]) }

        return (after + before)
            .filter { (at, terms, result) ->
                !isPartOf(text, at) && (isUnread(text, at) || isRight(terms, result))
            }.map { (_, _, result) -> result }
            .toList()
    }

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
