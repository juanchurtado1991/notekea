package app.notekea.chat.eval

/**
 * How an answer is checked for what it must hold: without commas, Markdown
 * emphasis and runs of spaces, so "**38** días" holds "38 días", and a day written 2026-12-06 is held by
 * "6 December", "December 6" or "6 de diciembre" too, and a number in words by its figure ([NumberWords]).
 */
internal object FairText {
    /** [text] as it is compared: lower case, with no commas, emphasis or runs of spaces. */
    fun plain(text: String): String = text
        .replace(oldValue = ",", newValue = "")
        .replace(regex = EMPHASIS, replacement = "")
        .replace(SPACES, " ")
        .lowercase()

    /** Whether [answer], already [plain], holds [wanted]: as written, its numbers as figures, or a day as words. */
    fun isHeld(wanted: String, answer: String): Boolean {
        val isWritten = plain(text = wanted) in answer
        val figured = NumberWords.figured(plain(wanted))

        val isFigured = isWhole(
            figured,
            NumberWords.figured(answer)
        )

        val isDay = daysOf(wanted = wanted).any { isWhole(it, answer) }

        return isWritten ||
            isFigured ||
            isDay
    }

    // [part] in [text], not inside a longer figure: "16 december" does not hold "6 december", nor "200000" "20000".
    private fun isWhole(part: String, text: String): Boolean {
        val whole = "(?<!\\d)${Regex.escape(part)}(?!\\d)"
        return Regex(pattern = whole).containsMatchIn(text)
    }

    // A day written 2026-12-06 as people write it: 6 december, december 6, 6 de diciembre.
    private fun daysOf(wanted: String): List<String> {
        val day = DAY.matchEntire(wanted.trim()) ?: return emptyList()
        val month = day.groupValues[2].toInt()
        val date = day.groupValues[3].toInt()
        val english = ENGLISH.getOrNull(month - 1) ?: return emptyList()
        val spanish = SPANISH[month - 1]
        return listOf("$date $english", "$english $date", "$date de $spanish")
    }

    private val EMPHASIS = Regex("[*`]")
    private val SPACES = Regex("\\s+")
    private val DAY = Regex("(\\d{4})-(\\d{2})-(\\d{2})")

    // Test code: the month names are a list on purpose.
    private val ENGLISH = listOf(
        "january",
        "february",
        "march",
        "april",
        "may",
        "june",
        "july",
        "august",
        "september",
        "october",
        "november",
        "december"
    )

    private val SPANISH = listOf(
        "enero",
        "febrero",
        "marzo",
        "abril",
        "mayo",
        "junio",
        "julio",
        "agosto",
        "septiembre",
        "octubre",
        "noviembre",
        "diciembre"
    )
}
