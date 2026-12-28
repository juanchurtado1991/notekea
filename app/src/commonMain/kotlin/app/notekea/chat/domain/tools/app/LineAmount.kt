package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.figures.Figure
import app.notekea.core.domain.figures.FigureReader

/**
 * The amount a tally item counts: a figure with its currency, else the line's last figure, never a date or a time ("|
 * 2026-08-05 | gas | $38 |" is 38).
 */
internal object LineAmount {
    private val CURRENCY = Regex("\\p{Sc}")

    fun of(text: String): Figure? {
        val figures = FigureReader(text).allIn(text)
        return figures.firstOrNull { it.unit?.matches(CURRENCY) == true } ?: figures.lastOrNull()
    }
}
