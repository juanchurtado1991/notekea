package app.notekea.cards.domain

data class CardChoices(val options: List<String>, val correct: Int) {
    fun isCorrect(chosen: Int): Boolean = chosen == correct
}
