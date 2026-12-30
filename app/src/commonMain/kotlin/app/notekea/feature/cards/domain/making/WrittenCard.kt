package app.notekea.feature.cards.domain.making

data class WrittenCard(
    val question: String,
    val answer: String,
    val subject: String = ""
)
