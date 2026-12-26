package app.notekea.core.notes.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.domain.index.TokenEstimate
import app.notekea.core.platform.composed

/** Lowercase and without accents (`Café` → `cafe`), however the accents are written. */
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

    /** A run of letters and digits. */
    val WORD = Regex("[\\p{L}\\p{N}]+")
    private val LETTERS = Regex("\\p{L}+")
    private val MARKS = Regex("[¿?¡!.,:;\"'()]")

    fun fold(text: String): String = foldInPlace(text.composed())

    /**
     * [fold] character for character, so positions in the folded text match the original: an accent written apart from
     * its letter stays there.
     */
    fun foldInPlace(text: String): String = buildString(text.length) {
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

    /**
     * The runs of letters and digits of [text], lowercase, with their accents: a language tells an ending by them. Read
     * letter by letter, as a search does it to every note and [WORD] takes several times longer.
     */
    fun writtenWords(text: String): List<String> = buildList {
        val lowered = text.composed().lowercase()
        var start = 0

        lowered.forEachIndexed { index, char ->
            // A letter of a rare script is two characters, each half of it.
            if (!char.isLetterOrDigit() && !char.isSurrogate()) {
                if (index > start) add(lowered.substring(start, index))
                start = index + 1
            }
        }

        if (start < lowered.length) add(lowered.substring(start))
    }

    /**
     * The words of [said] of [minLength] letters or more that [text] does not write, in any case. Each is looked for
     * whole, so "Luis" is no "Luisa"; in a script without spaces between words, inside the text (完了 in 完了にして).
     */
    fun missingIn(text: String, said: String, minLength: Int = 1): List<String> {
        val folded = fold(text)
        val written = wordsByScript(folded).toSet()

        return wordsByScript(said)
            .filter { it.length >= minLength }
            .distinct()
            .filterNot { word ->
                word in written || (TokenEstimate.isUnspaced(word.first()) && word in folded)
            }
    }

    // The words of [text], one of two scripts cut where they meet: "Homeの" is "home" and "の".
    private fun wordsByScript(text: String): List<String> = words(text).flatMap { word ->
        val starts = word.indices.filter {
            it == 0 || TokenEstimate.isUnspaced(word[it]) != TokenEstimate.isUnspaced(word[it - 1])
        }

        starts.zip(starts.drop(1) + word.length) { start, end -> word.substring(start, end) }
    }

    /** " folded words without punctuation ", a space at each end, so a phrase found in another matches only whole. */
    fun spaced(text: String): String = fold(text)
        .replace(MARKS, " ")
        .replace(StringPatterns.WHITESPACE, " ")
        .trim()
        .let { " $it " }

    /** Lowercase letters and digits alone, accents kept: `Café, 2!` → `café2`. A key that ignores spacing. */
    fun lettersAndDigits(text: String): String = text.composed().lowercase().filter { it.isLetterOrDigit() }
}
