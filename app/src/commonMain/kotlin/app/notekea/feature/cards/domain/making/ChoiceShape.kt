package app.notekea.feature.cards.domain.making

object ChoiceShape {
    private const val MOST_TIMES = 2
    private const val SPARE_WORDS = 2

    fun isAlike(wrong: String, right: String): Boolean {
        val isNumbered = wrong.any { it.isDigit() } == right.any { it.isDigit() }
        val (fewer, more) = listOf(wordsOf(wrong), wordsOf(right)).sorted()
        return isNumbered && more <= fewer * MOST_TIMES + SPARE_WORDS
    }

    private fun wordsOf(text: String): Int = text.split(' ').count { it.isNotBlank() }
}
