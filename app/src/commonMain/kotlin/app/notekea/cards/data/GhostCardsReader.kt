package app.notekea.cards.data

import app.notekea.cards.domain.CardKind
import app.notekea.cards.domain.CardsReader
import app.notekea.cards.domain.ChosenLines
import app.notekea.cards.domain.WrittenCard
import app.notekea.core.data.jsonOrNull
import com.ghost.serialization.Ghost

/**
 * [CardsReader] over Ghost: a reply that is not the JSON asked for is none. Cards cut before their end (a line's cards
 * of long answers are more than their room) keep the ones written whole.
 */
class GhostCardsReader : CardsReader {
    override fun read(json: String): List<WrittenCard>? = cardsOf(json) ?: cardsOf(closed(json))

    override fun chosen(json: String): ChosenLines? = jsonOrNull {
        val worth = Ghost.deserialize<WorthJson>(json)

        ChosenLines(
            worth.language.trim(),
            worth.lines
        )
    }

    override fun kind(json: String): CardKind? = jsonOrNull {
        CardKind.ofId(Ghost.deserialize<KindJson>(json).kind.trim())
    }

    private fun cardsOf(json: String): List<WrittenCard>? = jsonOrNull {
        Ghost
            .deserialize<CardsJson>(json)
            .cards
            .map {
                WrittenCard(
                    it.question.trim(),
                    it.answer.trim(),
                    it.subject.trim()
                )
            }
    }

    // What follows the last card written whole is left out, and the list and the reply are closed.
    private fun closed(json: String): String = json.substringBeforeLast(delimiter = CARD_END) + LIST_END

    private companion object {
        const val CARD_END = "},"
        const val LIST_END = "}]}"
    }
}
