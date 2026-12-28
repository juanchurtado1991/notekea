package app.notekea.core.domain.time

import app.notekea.core.domain.StringPatterns

/**
 * The digits of every script, told by its nought: Unicode keeps the ten of each together and in order, `٠` to `٩`.
 * Those of the few scripts whose letters take two characters each (Adlam, Chakma) are not read.
 */
internal object ScriptDigits {
    private const val WESTERN_NINE = '9'

    /** [text] with its digits, of whatever script, as `0` to `9`. */
    fun toWestern(text: String): String =
        if (text.none { it > WESTERN_NINE && it.isDigit() }) text else text.map { westernOf(it) }.joinToString("")

    /** [text] with its digits `0` to `9` as those of the script of [zero]. */
    fun toScriptOf(zero: Char, text: String): String {
        if (zero == StringPatterns.ZERO_CHAR) return text

        return text
            .map { if (it in StringPatterns.ZERO_CHAR..WESTERN_NINE) zero + (it - StringPatterns.ZERO_CHAR) else it }
            .joinToString("")
    }

    /** The nought of the script [char] is a digit of; null when it is none. */
    fun zeroOf(char: Char): Char? = char.digitToIntOrNull()?.let { char - it }

    private fun westernOf(char: Char): Char = char.digitToIntOrNull()?.let { StringPatterns.ZERO_CHAR + it } ?: char
}
