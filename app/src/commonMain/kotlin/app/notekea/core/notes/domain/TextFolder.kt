package app.notekea.core.notes.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.domain.index.TokenEstimate
import app.notekea.core.platform.composed
import app.notekea.core.platform.decomposed

/** Lowercase and without accents (`Café` → `cafe`), however the accents are written. */
object TextFolder {
    // The alphabets whose accents are apart from their letters: in Latin, Greek and Cyrillic, with their extensions.
    private val ACCENTED = listOf('\u00C0'..'\u024F', '\u0370'..'\u052F', '\u1E00'..'\u1FFF')

    // To Unicode a stroke is part of its letter, not an accent.
    private val STROKED = "đðħıłŀŉøŧ".zip("ddhillnot").toMap()

    private val UNACCENTED: Map<Char, Char> = STROKED + ACCENTED
        .flatten()
        .filter { it.isLetter() }
        .associateWith { decomposed(it.toString()).first() }
        .filter { (accented, plain) -> accented != plain }

    /** A run of letters, with their marks (the vowels of Hindi or Thai), and digits. */
    val WORD = Regex("[\\p{L}\\p{N}][\\p{L}\\p{M}\\p{N}]*")
    private val LETTERS = Regex("\\p{L}[\\p{L}\\p{M}]*")

    /** The accents that joined no letter ("ọ́" has two), and the marks that dress an emoji. */
    const val LOOSE_MARKS = "[\\u0300-\\u036F${StringPatterns.EMOJI_MARKS}]"
    private val LOOSE_MARK = Regex(LOOSE_MARKS)
    private val MARKS = Regex("[¿?¡!.,:;\"'()]")

    fun fold(text: String): String = foldInPlace(text.composed()).replace(LOOSE_MARK, "")

    /** Whether [text], folded in place, holds marks that [fold] drops. */
    fun hasLooseMarks(text: String): Boolean = LOOSE_MARK.containsMatchIn(text)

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
