package app.notekea.cards.data

import app.notekea.cards.domain.CardsReader
import app.notekea.cards.domain.ProposedCard
import com.ghost.serialization.Ghost
import com.ghost.serialization.exception.GhostJsonException

/**
 * [CardsReader] over Ghost: a reply that is not the cards' JSON is none. One cut before its end (sixteen cards of long
 * sentences are more than its room) keeps the cards written whole.
 */
class GhostCardsReader : CardsReader {
    override fun read(json: String): List<ProposedCard>? =
        cardsOf(json = json) ?: cardsOf(json = closed(json = json))

    private fun cardsOf(json: String): List<ProposedCard>? = try {
        Ghost
            .deserialize<CardsDto>(json)
            .cards
            .map {
                ProposedCard(
                    question = it.question.trim(),
                    answer = it.answer.trim(),
                    sentence = it.sentence.trim(),
                    subject = it.subject.trim(),
                    isLasting = it.lasting.trim().lowercase() != "no"
                )
            }
    } catch (_: GhostJsonException) {
        null
    }

    // What follows the last card written whole is left out, and the list and the reply are closed.
    private fun closed(json: String): String =
        json.substringBeforeLast(delimiter = CARD_END) + LIST_END

    private companion object {
        const val CARD_END = "},"
        const val LIST_END = "}]}"
    }
}
