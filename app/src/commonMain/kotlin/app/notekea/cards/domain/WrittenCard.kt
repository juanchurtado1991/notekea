package app.notekea.cards.domain

/** A card as the model writes it: its [question] and [answer], and for a new card what it is about ([subject]). */
data class WrittenCard(
    val question: String,
    val answer: String,
    val subject: String = ""
)
