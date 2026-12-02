package app.notekea.cards.domain

/** Reads the model's JSON of the cards it writes; null when the reply is not it. */
fun interface CardsReader {
    fun read(json: String): List<WrittenCard>?
}
