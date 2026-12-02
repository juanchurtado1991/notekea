package app.notekea.cards.domain

/**
 * A card as the model writes it: its [question] and [answer], and for a new card the number of the note's line it is
 * from ([line], none when 0), what it is about ([subject]) and whether it is worth knowing for long ([isLasting]).
 */
data class WrittenCard(
    val question: String,
    val answer: String,
    val line: Int = 0,
    val subject: String = "",
    val isLasting: Boolean = true
)
