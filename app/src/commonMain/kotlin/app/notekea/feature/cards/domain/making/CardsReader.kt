package app.notekea.feature.cards.domain.making

import app.notekea.feature.cards.domain.studied.ChosenLines

interface CardsReader {
    fun read(json: String): List<WrittenCard>?

    fun chosen(json: String): ChosenLines?

    fun kind(json: String): CardKind?
}
