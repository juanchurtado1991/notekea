package app.notekea.feature.editor.domain.blocks

import app.notekea.core.notes.domain.cards.CardLine

data class DeckBlock(val cards: List<PlacedCard>) {
    data class PlacedCard(
        val card: CardLine,
        val line: IntRange,
        val whole: IntRange = line
    )

    companion object {
        fun of(text: String): DeckBlock? {
            val cards = mutableListOf<PlacedCard>()
            var start = 0

            for (line in text.lines()) {
                val card = CardLine.of(line)

                val isOther =
                    card == null &&
                        line.isNotBlank() &&
                        !CardLine.isSchedule(line)

                if (isOther) return null
                val range = start until start + line.length

                val isScheduleOfLast =
                    card == null &&
                        line.isNotBlank() &&
                        cards.isNotEmpty()

                if (card != null) {
                    cards += PlacedCard(card, range)
                } else if (isScheduleOfLast) {
                    val scheduled = cards.last()

                    cards[cards.lastIndex] = scheduled.copy(whole = scheduled.line.first..range.last)
                }

                start += line.length + 1
            }

            return DeckBlock(cards = cards).takeIf { cards.isNotEmpty() }
        }
    }
}
