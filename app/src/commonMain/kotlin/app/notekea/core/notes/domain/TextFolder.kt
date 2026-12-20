package app.notekea.core.notes.domain

/**
 * Text for searching and matching words: lowercase and without accents (`Café` → `cafe`), one character for one
 * character, so a position found in the folded text is the same position in the original and highlights land on the
 * right letters. Every reader that matches words written with or without accents folds them here.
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

    private val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")
    private val LETTERS = Regex(pattern = "\\p{L}+")

    fun fold(text: String): String = buildString(capacity = text.length) {
        text.forEach { char ->
            val lower = char.lowercaseChar()
            append(UNACCENTED[lower] ?: lower)
        }
    }

    /**
     * The words of [text], folded, in order: its runs of letters and digits, of letters alone when not [withDigits]
     * ("dec2024" has the month "dec"), each of [minLength] characters or more.
     */
    fun words(text: String, minLength: Int = 1, withDigits: Boolean = true): List<String> =
        (if (withDigits) WORD else LETTERS)
            .findAll(input = fold(text = text))
            .map { it.value }
            .filter { it.length >= minLength }
            .toList()
}
