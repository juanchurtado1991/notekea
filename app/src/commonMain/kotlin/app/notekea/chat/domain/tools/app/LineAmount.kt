package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.figures.FigureValues
import app.notekea.core.domain.time.CalendarDate

/**
 * The amount a tally item counts: a figure with its currency, else the line's last figure, never a date or a time ("|
 * 2026-08-05 | gas | $38 |" is 38).
 */
internal object LineAmount {
    fun of(text: String): Double? {
        val plain = text
            .replace(CalendarDate.ISO_DAY, " ")
            .replace(TIME, " ")

        val priced = PRICED
            .find(plain)
            ?.let {
                it.groupValues[1].ifEmpty {
                    it.groupValues[2]
                }
            }?.let { FigureValues.valueOf(it) }

        return priced ?: FigureValues.allIn(plain).lastOrNull()
    }

    private val TIME = Regex("\\b\\d{1,2}:\\d{2}\\b")
    private val PRICED = Regex("\\p{Sc}\\s?(\\d[\\d.,]*)|(\\d[\\d.,]*)\\s?\\p{Sc}")
}
