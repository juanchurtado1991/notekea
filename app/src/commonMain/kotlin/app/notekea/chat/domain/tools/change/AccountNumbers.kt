package app.notekea.chat.domain.tools.change

/**
 * The numbers of cards and bank accounts a text writes, told by the check digits their standards give them: a phone, a
 * span of dates or a book's ISBN has as many digits and is none.
 */
internal object AccountNumbers {
    // As long as a card's shortest number or more, in one run or in groups, one space or hyphen between them.
    private val LONG = Regex("\\d(?:[ -]?\\d){12,}")
    private val IBAN = Regex("\\b[A-Z]{2}\\d{2}(?: ?[A-Z0-9]{4}){2,7}(?: ?[A-Z0-9]{1,3})?\\b")

    private const val TEN = 10
    private const val MOST_DIGIT = 9
    private const val COUNTRY_AND_CHECK = 4
    private const val LETTERS_TOO = 36
    private const val IBAN_DIVISOR = 97

    /** Whether [text] writes one, or a number as long that no check digit tells: the person says whether to keep it. */
    fun mayBeIn(text: String): Boolean = LONG.containsMatchIn(text) || IBAN.containsMatchIn(text)

    fun isIn(text: String): Boolean =
        LONG.findAll(text).any { isCard(it.value) } || IBAN.findAll(text).any { isIban(it.value) }

    // The Luhn sum: from the last digit, every second one doubled and its digits added.
    private fun isCard(written: String): Boolean {
        val digits = written.filter { it.isDigit() }.map { it.digitToInt() }.reversed()

        val sum = digits.withIndex().sumOf { (index, digit) ->
            val value = if (index % 2 == 0) digit else digit * 2
            if (value > MOST_DIGIT) value - MOST_DIGIT else value
        }

        return sum % TEN == 0
    }

    // ISO 13616: its first four signs at the end and each letter as its number, the rest by 97 is 1.
    private fun isIban(written: String): Boolean {
        val signs = written.filterNot { it == ' ' }
        val moved = signs.drop(COUNTRY_AND_CHECK) + signs.take(COUNTRY_AND_CHECK)
        val digits = moved.map { it.digitToInt(LETTERS_TOO) }.joinToString("")
        return digits.fold(0) { rest, digit -> (rest * TEN + digit.digitToInt()) % IBAN_DIVISOR } == 1
    }
}
