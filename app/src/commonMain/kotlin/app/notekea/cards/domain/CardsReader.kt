package app.notekea.cards.domain

/** Reads the model's JSON replies of the cards' making; null when a reply is not what was asked for. */
interface CardsReader {
    /** The cards the model writes. */
    fun read(json: String): List<WrittenCard>?

    /** The lines the model finds worth a card. */
    fun chosen(json: String): ChosenLines?

    /** What kind of thing the model finds a card asks. */
    fun kind(json: String): CardKind?
}
