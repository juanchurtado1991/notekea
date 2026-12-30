package app.notekea.feature.cards.domain.making

data class CardChoices(val options: List<String>, val correct: Int) {
    fun isCorrect(chosen: Int): Boolean = chosen == correct
}
