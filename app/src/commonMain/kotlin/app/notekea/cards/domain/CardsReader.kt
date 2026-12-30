package app.notekea.cards.domain

interface CardsReader {
    fun read(json: String): List<WrittenCard>?

    fun chosen(json: String): ChosenLines?

    fun kind(json: String): CardKind?
}
