package app.notekea.feature.cards.domain.making

import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.cards.domain.format.CardPatterns

internal object CardWords {
    fun of(text: String, isDecimalWhole: Boolean = false): List<String> = if (isDecimalWhole) {
        DECIMAL
            .findAll(input = TextFolder.fold(text))
            .map { it.value }
            .toList()
    } else {
        TextFolder.words(text)
    }

    fun namingOf(text: String): List<String> {
        val words = of(text)

        val naming = words.filter { word ->
            word.length >= NAMING || word.any { it.isDigit() }
        }

        return naming.ifEmpty { words }
    }

    fun writes(text: String, word: String): Boolean =
        TextFolder.missingIn(text, word).isEmpty() || of(text = text).any { isFormOf(it, word) }

    private fun isFormOf(one: String, other: String): Boolean {
        val shared = one.commonPrefixWith(other).length
        val isEnding = one.length - shared <= ENDING && other.length - shared <= ENDING
        return one == other || (shared >= STEM && isEnding)
    }

    private const val NAMING = 4
    private const val STEM = 5
    private const val ENDING = 2
    private val DECIMAL = Regex("${CardPatterns.WORD.pattern}(?:[.,][\\p{N}]+)*+")
}
