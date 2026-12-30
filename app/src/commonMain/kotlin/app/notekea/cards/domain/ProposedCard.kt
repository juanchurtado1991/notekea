package app.notekea.cards.domain

data class ProposedCard(
    val question: String,
    val answer: String,
    val sentence: String,
    val subject: String = ""
)
