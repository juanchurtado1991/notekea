package app.notekea.cards.domain

/**
 * Whether a wrong option looks like the right answer, so choosing needs remembering (dogfood 2026-12-08: "más de 7
 * años" among three long phrases gave itself away): a number when the answer has one, none when it has none, and
 * about as many words.
 */
object ChoiceShape {
    // "Lima" and "Bogotá D.C." are alike; one word and a sentence of eight are not.
    private const val MOST_TIMES = 2
    private const val SPARE_WORDS = 2

    fun isAlike(wrong: String, right: String): Boolean {
        val isNumbered = wrong.any { it.isDigit() } == right.any { it.isDigit() }
        val (fewer, more) = listOf(wordsOf(text = wrong), wordsOf(text = right)).sorted()
        return isNumbered && more <= fewer * MOST_TIMES + SPARE_WORDS
    }

    private fun wordsOf(text: String): Int = text.split(' ').count { it.isNotBlank() }
}
