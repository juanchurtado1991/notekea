package app.notekea.core.common.time

import app.notekea.core.common.StringPatterns

/** Each script's ten digits are contiguous from its zero; two-char scripts (Adlam, Chakma) are not read. */
internal object ScriptDigits {
    private const val WESTERN_NINE = '9'

    fun toWestern(text: String): String =
        if (text.none { it > WESTERN_NINE && it.isDigit() }) text else text.map { westernOf(it) }.joinToString("")

    fun toScriptOf(zero: Char, text: String): String {
        if (zero == StringPatterns.ZERO_CHAR) return text

        return text
            .map { if (it in StringPatterns.ZERO_CHAR..WESTERN_NINE) zero + (it - StringPatterns.ZERO_CHAR) else it }
            .joinToString("")
    }

    fun zeroOf(char: Char): Char? = char.digitToIntOrNull()?.let { char - it }

    private fun westernOf(char: Char): Char = char.digitToIntOrNull()?.let { StringPatterns.ZERO_CHAR + it } ?: char
}
