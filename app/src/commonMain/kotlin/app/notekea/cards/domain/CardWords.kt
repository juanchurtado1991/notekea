package app.notekea.cards.domain

import app.notekea.core.notes.domain.TextFolder

/** How a card's words are compared with a text's: folded, and a word in another of its forms is the same word. */
internal object CardWords {
    /** The words of [text], folded; a number with decimals ("3,5") one word when [isDecimalWhole]. */
    fun of(text: String, isDecimalWhole: Boolean = false): List<String> {
        val word = if (isDecimalWhole) DECIMAL else WORD

        return word
            .findAll(input = TextFolder.fold(text = text))
            .map { it.value }
            .toList()
    }

    /**
     * The words of [text] that name something: of four letters or more, or with a digit ("Delicias 40"); "de" or "the"
     * name nothing. A text of short words only, "Ana", is named by all of them.
     */
    fun namingOf(text: String): List<String> {
        val words = of(text = text)

        val naming = words.filter { word ->
            word.length >= NAMING || word.any { it.isDigit() }
        }

        return naming.ifEmpty { words }
    }

    /** Whether [text] writes [word], or a form of it. */
    fun writes(text: String, word: String): Boolean =
        of(text = text).any { isFormOf(one = it, other = word) }

    // Two forms of one word share their start and differ only in their ending, two letters at most: "entregado" is
    // "entregada" and "vendidos" is "vendido"; "contrato" is not "contraseña".
    private fun isFormOf(one: String, other: String): Boolean {
        val shared = one.commonPrefixWith(other = other).length
        val isEnding = one.length - shared <= ENDING && other.length - shared <= ENDING
        return one == other || (shared >= STEM && isEnding)
    }

    private const val NAMING = 4
    private const val STEM = 5
    private const val ENDING = 2
    private val WORD = CardPatterns.WORD
    private val DECIMAL = Regex(pattern = "${WORD.pattern}(?:[.,][\\p{N}]+)*")
}
