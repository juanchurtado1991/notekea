package app.notekea.feature.cards.data

import app.notekea.core.platform.data.jsonOrNull
import app.notekea.feature.cards.domain.making.CardKind
import app.notekea.feature.cards.domain.making.CardsReader
import app.notekea.feature.cards.domain.making.WrittenCard
import app.notekea.feature.cards.domain.studied.ChosenLines
import com.ghost.serialization.Ghost

class GhostCardsReader : CardsReader {
    override fun read(json: String): List<WrittenCard>? = cardsOf(json) ?: cardsOf(closed(json))

    override fun chosen(json: String): ChosenLines? = jsonOrNull {
        val worth = Ghost.deserialize<WorthJson>(json)

        ChosenLines(worth.language.trim(), worth.lines)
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

    private fun closed(json: String): String = json.substringBeforeLast(delimiter = CARD_END) + LIST_END

    private companion object {
        const val CARD_END = "},"
        const val LIST_END = "}]}"
    }
}
