package app.notekea.feature.cards.domain.making

data class ProposedCard(
    val question: String,
    val answer: String,
    val sentence: String,
    val subject: String = ""
)
