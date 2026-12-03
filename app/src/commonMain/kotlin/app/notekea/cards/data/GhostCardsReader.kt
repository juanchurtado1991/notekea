package app.notekea.cards.data

import app.notekea.cards.domain.CardKind
import app.notekea.cards.domain.CardsReader
import app.notekea.cards.domain.ChosenLines
import app.notekea.cards.domain.WrittenCard
import com.ghost.serialization.Ghost
import com.ghost.serialization.exception.GhostJsonException

/**
 * [CardsReader] over Ghost: a reply that is not the JSON asked for is none. Cards cut before their end (a line's cards
 * of long answers are more than their room) keep the ones written whole.
 */
class GhostCardsReader : CardsReader {
    override fun read(json: String): List<WrittenCard>? =
        cardsOf(json = json) ?: cardsOf(json = closed(json = json))

    override fun chosen(json: String): ChosenLines? = try {
        val worth = Ghost.deserialize<WorthDto>(json)

        ChosenLines(
            language = worth.language.trim(),
            lines = worth.lines
        )
    } catch (_: GhostJsonException) {
        null
    }

    override fun kind(json: String): CardKind? = try {
        CardKind.ofId(id = Ghost.deserialize<KindDto>(json).kind.trim())
    } catch (_: GhostJsonException) {
        null
    }

    private fun cardsOf(json: String): List<WrittenCard>? = try {
        Ghost
            .deserialize<CardsDto>(json)
            .cards
            .map {
                WrittenCard(
                    question = it.question.trim(),
                    answer = it.answer.trim(),
                    subject = it.subject.trim()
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
