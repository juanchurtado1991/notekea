package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.figures.Figure

/** What figures add up to. */
internal object FigureSum {
    private const val EACH = " and "

    /** The sum as a person writes it; one for each unit when they are of several: euros and dollars make no total. */
    fun of(figures: List<Figure>): String {
        if (unitsOf(figures).size < 2) return totalOf(figures)

        return figures
            .groupBy { it.unit }
            .map { (unit, own) -> listOfNotNull(totalOf(own), unit).joinToString(" ") }
            .joinToString(EACH)
    }

    fun unitsOf(figures: List<Figure>): List<String> = figures.mapNotNull { it.unit }.distinct()

    private fun totalOf(figures: List<Figure>): String = Arithmetic.written(figures.sumOf { it.value })
}
