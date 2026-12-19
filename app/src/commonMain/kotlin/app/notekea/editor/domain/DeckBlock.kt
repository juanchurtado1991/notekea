package app.notekea.editor.domain

import app.notekea.core.notes.domain.CardLine

/** A block of a deck's note that holds only study cards, each with its place in the block. */
data class DeckBlock(val cards: List<PlacedCard>) {
    /** A card of the block: its line is at [line] of it, and with its schedule's line under it, at [whole]. */
    data class PlacedCard(
        val card: CardLine,
        val line: IntRange,
        val whole: IntRange = line
    )

    companion object {
        /** The cards of [text], a block's; null when a line of it is neither a card, its schedule, nor blank. */
        fun of(text: String): DeckBlock? {
            val cards = mutableListOf<PlacedCard>()
            var start = 0

            for (line in text.lines()) {
                val card = CardLine.of(line = line)

                val isOther =
                    card == null &&
                        line.isNotBlank() &&
                        !CardLine.isSchedule(line = line)

                if (isOther) return null
                val range = start until start + line.length

                val isScheduleOfLast =
                    card == null &&
                        line.isNotBlank() &&
                        cards.isNotEmpty()

                if (card != null) {
                    cards += PlacedCard(card = card, line = range)
                } else if (isScheduleOfLast) {
                    val scheduled = cards.last()

                    cards[cards.lastIndex] = scheduled.copy(
                        whole = scheduled.line.first..range.last
                    )
                }

                start += line.length + 1
            }

            return DeckBlock(cards = cards).takeIf { cards.isNotEmpty() }
        }
    }
}
