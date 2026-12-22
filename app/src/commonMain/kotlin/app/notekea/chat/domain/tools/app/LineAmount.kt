package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.figures.FigureValues

/**
 * The amount a tally item counts: a figure with its currency, else the line's last figure, never a date or a time ("|
 * 2026-08-05 | gas | $38 |" is 38).
 */
internal object LineAmount {
    fun of(text: String): Double? {
        val plain = text
            .replace(regex = DATE, replacement = " ")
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

    private val DATE = Regex("\\d{4}-\\d{2}-\\d{2}")
    private val TIME = Regex("\\b\\d{1,2}:\\d{2}\\b")
    private val PRICED = Regex("[$€£]\\s?(\\d[\\d.,]*)|(\\d[\\d.,]*)\\s?[$€£]")
}
