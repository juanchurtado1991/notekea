package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.figures.Figure
import app.notekea.core.domain.figures.FigureReader

/**
 * The amount a tally item counts: a figure with its currency, else the line's last figure, never a date or a time ("|
 * 2026-08-05 | gas | $38 |" is 38) nor the digit of a unit, whose word comes right after another figure ("120 m2").
 */
internal object LineAmount {
    private val CURRENCY = Regex("\\p{Sc}")
    private val UNIT = Regex("\\s?\\p{L}+")

    fun of(text: String): Figure? {
        val figures = FigureReader(text).allIn(text)
        return figures.firstOrNull { it.unit?.matches(CURRENCY) == true }
            ?: figures.lastOrNull { figure -> figures.none { isUnitOf(it, figure, text) } }
    }

    // Whether [digit] is that of the unit [text] writes right after [figure].
    private fun isUnitOf(figure: Figure, digit: Figure, text: String): Boolean =
        digit.range.first > figure.range.last &&
            text.substring(figure.range.last + 1, digit.range.first).matches(UNIT)
}
