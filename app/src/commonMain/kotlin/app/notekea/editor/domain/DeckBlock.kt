package app.notekea.editor.domain

import app.notekea.core.notes.domain.CardLine

/** A block of a deck's note that holds only study cards, each with where its line starts in the block. */
data class DeckBlock(val cards: List<PlacedCard>) {
    /** A card of the block, its line starting [start] characters into it. */
    data class PlacedCard(
        val card: CardLine,
        val start: Int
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
                if (card != null) cards += PlacedCard(card = card, start = start)
                start += line.length + 1
            }

            return DeckBlock(cards = cards).takeIf { cards.isNotEmpty() }
        }
    }
}
