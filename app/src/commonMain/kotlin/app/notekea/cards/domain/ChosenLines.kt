package app.notekea.cards.domain

/** The lines of a note the model finds worth a card, by their numbers, and the [language] the note is written in. */
data class ChosenLines(
    val language: String,
    val lines: List<Int>
)
