package app.notekea.feature.chat.domain.tools.app

import app.notekea.core.common.figures.Figure

internal object FigureSum {
    private const val EACH = " and "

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
