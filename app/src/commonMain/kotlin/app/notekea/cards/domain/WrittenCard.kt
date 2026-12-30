package app.notekea.cards.domain

data class WrittenCard(
    val question: String,
    val answer: String,
    val subject: String = ""
)
