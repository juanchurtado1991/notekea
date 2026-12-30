package app.notekea.feature.cards.domain.study

import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.cards.CardLine

internal object CardScheduleComment {
    data class Part(
        val due: CalendarDate,
        val interval: Int,
        val ease: Int
    )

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
