package app.notekea.core.notes.domain

/**
 * Lowercase and without accents (`Café` → `cafe`), character for character, so positions in the folded text match the
 * original.
 */
object TextFolder {
    private val UNACCENTED: Map<Char, Char> = mapOf(
        'a' to "àáâãäåāăą",
        'c' to "çćĉċč",
        'd' to "ďđ",
        'e' to "èéêëēĕėęě",
        'g' to "ĝğġģ",
        'i' to "ìíîïĩīĭįı",
        'l' to "ĺļľŀł",
        'n' to "ñńņňŉ",
        'o' to "òóôõöøōŏő",
        'r' to "ŕŗř",
        'u' to "ùúûüũūŭůűų",
        'y' to "ýÿŷ",
        's' to "śŝşš",
        't' to "ţťŧ",
        'z' to "źżž"
    ).flatMap { (plain, accented) ->
        accented.map {
            it to plain
        }
    }.toMap()

    private val WORD = Regex("[\\p{L}\\p{N}]+")
    private val LETTERS = Regex("\\p{L}+")

    fun fold(text: String): String = buildString(text.length) {
        text.forEach { char ->
            val lower = char.lowercaseChar()
            append(UNACCENTED[lower] ?: lower)
        }
    }

    /**
     * Folded runs of letters and digits (letters alone without [withDigits]: "dec2024" gives "dec"), each at least
     * [minLength] long.
     */
    fun words(text: String, minLength: Int = 1, withDigits: Boolean = true): List<String> =
        (if (withDigits) WORD else LETTERS)
            .findAll(input = fold(text))
            .map { it.value }
            .filter { it.length >= minLength }
            .toList()
}
