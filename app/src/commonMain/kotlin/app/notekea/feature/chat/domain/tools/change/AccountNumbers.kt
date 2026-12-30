package app.notekea.feature.chat.domain.tools.change

/**
 * Check digits tell which surely are numbers of a card or account; one long number in ten passes a card's by chance.
 */
internal object AccountNumbers {
    private val LONG = Regex("\\d[\\d -]{11,}\\d")

    private const val IBAN = "\\b[A-Z]{2}\\d{2}(?:[ -]*[A-Z0-9]{4}){2,7}(?:[ -]*[A-Z0-9]{1,3})?\\b"
    private val IN_CAPITALS = Regex(IBAN)

    private val IN_ANY_CASE = Regex(IBAN, RegexOption.IGNORE_CASE)

    private val CARD_DIGITS = 13..19
    private const val TEN = 10
    private const val MOST_DIGIT = 9
    private const val COUNTRY_AND_CHECK = 4
    private const val LETTERS_TOO = 36
    private const val IBAN_DIVISOR = 97

    fun mayBeIn(text: String): Boolean = LONG.containsMatchIn(text) || IN_CAPITALS.containsMatchIn(text)

    fun isIn(text: String): Boolean =
        LONG.findAll(text).any { isCard(it.value) } || IN_ANY_CASE.findAll(text).any { isIban(it.value) }

    private fun isCard(written: String): Boolean {
        val digits = written.filter { it.isDigit() }.map { it.digitToInt() }.reversed()

        val sum = digits.withIndex().sumOf { (index, digit) ->
            val value = if (index % 2 == 0) digit else digit * 2
            if (value > MOST_DIGIT) value - MOST_DIGIT else value
        }

        return digits.size in CARD_DIGITS && sum % TEN == 0
    }

    // ISO 13616: first four characters moved to the end, letters as numbers, remainder by 97 must be 1.
    private fun isIban(written: String): Boolean {
        val signs = written.filter { it.isLetterOrDigit() }
        val moved = signs.drop(COUNTRY_AND_CHECK) + signs.take(COUNTRY_AND_CHECK)
        val digits = moved.map { it.digitToInt(LETTERS_TOO) }.joinToString("")
        return digits.fold(0) { rest, digit -> (rest * TEN + digit.digitToInt()) % IBAN_DIVISOR } == 1
    }
}
