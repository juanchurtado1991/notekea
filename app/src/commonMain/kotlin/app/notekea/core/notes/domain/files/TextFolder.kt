package app.notekea.core.notes.domain.files

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.text.composed
import app.notekea.core.common.text.decomposed
import app.notekea.core.notes.domain.index.TokenEstimate

object TextFolder {
    private val ACCENTED = listOf('\u00C0'..'\u024F', '\u0370'..'\u052F', '\u1E00'..'\u1FFF')

    // Unicode treats a stroke as part of its letter, not an accent.
    private val STROKED = "đðħıłŀŉøŧ".zip("ddhillnot").toMap()

    private val UNACCENTED: Map<Char, Char> = STROKED + ACCENTED
        .flatten()
        .filter { it.isLetter() }
        .associateWith { decomposed(it.toString()).first() }
        .filter { (accented, plain) -> accented != plain }

    val WORD = Regex("[\\p{L}\\p{N}][\\p{L}\\p{M}\\p{N}]*")
    private val LETTERS = Regex("\\p{L}[\\p{L}\\p{M}]*")

    const val LOOSE_MARKS = "[\\u0300-\\u036F${StringPatterns.EMOJI_MARKS}]"
    private val LOOSE_MARK = Regex(LOOSE_MARKS)
    private val MARKS = Regex("[¿?¡!.,:;\"'()]")

    fun fold(text: String): String = foldInPlace(text.composed()).replace(LOOSE_MARK, "")

    fun hasLooseMarks(text: String): Boolean = LOOSE_MARK.containsMatchIn(text)

    /** Character-for-character fold, so positions match the original; separate accents stay. */
    fun foldInPlace(text: String): String = buildString(text.length) {
        text.forEach { char ->
            val lower = char.lowercaseChar()
            append(UNACCENTED[lower] ?: lower)
        }
    }

    fun words(text: String, minLength: Int = 1, withDigits: Boolean = true): List<String> =
        (if (withDigits) WORD else LETTERS)
            .findAll(input = fold(text))
            .map { it.value }
            .filter { it.length >= minLength }
            .toList()

    /** Matched whole ("Luis" is not "Luisa"), except inside text for scripts without spaces. */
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

    private fun wordsByScript(text: String): List<String> = words(text).flatMap { word ->
        val starts = word.indices.filter {
            it == 0 || TokenEstimate.isUnspaced(word[it]) != TokenEstimate.isUnspaced(word[it - 1])
        }

        starts.zip(starts.drop(1) + word.length) { start, end -> word.substring(start, end) }
    }

    fun spaced(text: String): String = fold(text)
        .replace(MARKS, " ")
        .replace(StringPatterns.WHITESPACE, " ")
        .trim()
        .let { " $it " }

    fun lettersAndDigits(text: String): String = text.composed().lowercase().filter { it.isLetterOrDigit() }
}
