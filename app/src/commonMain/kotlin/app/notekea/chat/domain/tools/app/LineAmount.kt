package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.figures.Figure
import app.notekea.core.domain.figures.FigureReader

/**
 * The amount a tally item counts: a figure with its currency, else the line's last figure, never a date or a time ("|
 * 2026-08-05 | gas | $38 |" is 38) nor the one digit joined to a unit after its number ("120 m2").
 */
internal object LineAmount {
    private val CURRENCY = Regex("\\p{Sc}")
    private val UNIT = Regex("\\d\\s?\\p{L}+\\d$")

    fun of(text: String): Figure? {
        val figures = FigureReader(text).allIn(text)
        return figures.firstOrNull { it.unit?.matches(CURRENCY) == true }
            ?: figures.lastOrNull { !UNIT.containsMatchIn(text.take(it.range.last + 1)) }
            ?: figures.lastOrNull()
    }
}
