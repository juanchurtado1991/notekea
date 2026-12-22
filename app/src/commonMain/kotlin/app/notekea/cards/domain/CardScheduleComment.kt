package app.notekea.cards.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.CardLine

/**
 * A card's `<!--SR:...-->` comment as Obsidian's Spaced Repetition plugin writes it: one `!YYYY-MM-DD,interval,ease`
 * part per side, in the order of [StudyCard.side], so a two-way card's may hold two
 * (`<!--SR:!2026-12-01,3,250!2026-12-02,4,270-->`). A side with no part is new.
 */
internal object CardScheduleComment {
    /** One side's schedule. */
    data class Part(
        val due: CalendarDate,
        val interval: Int,
        val ease: Int
    )

    /** The parts of [comment], one per side that has been answered. */
    fun partsOf(comment: String): List<Part> = CardLine
        .SCHEDULE_PART
        .findAll(input = comment)
        .map { match ->
            val values = match
                .groupValues
                .drop(n = 1)
                .map { it.toInt() }

            Part(
                CalendarDate(
                    values[0],
                    values[1],
                    values[2]
                ),
                values[3],
                values[4]
            )
        }.toList()

    /**
     * [comment] (null when the card has none) with [card]'s part written in place of the one its side had; a side
     * not answered yet adds its part after the others', as the plugin does.
     */
    fun written(card: StudyCard, due: CalendarDate, comment: String?): String {
        val parts = comment?.let { partsOf(it) }.orEmpty().toMutableList()
        val part = Part(due, card.interval, card.ease)
        if (card.side < parts.size) parts[card.side] = part else parts += part

        val written = parts.joinToString("") {
            "!${it.due.iso},${it.interval},${it.ease}"
        }

        return CardLine.SCHEDULE_OPEN + written + CardLine.SCHEDULE_CLOSE
    }
}
