package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.figures.Figure
import kotlin.math.abs

/** What figures add up to, and what the reader of the sum is told of how they were read. */
internal object FigureSum {
    private const val SEPARATOR = "; "
    private const val EACH = " and "
    private const val UNCLEAR = ", as nothing there tells thousands from decimals"

    /** The sum as a person writes it; one for each unit when they are of several: euros and dollars make no total. */
    fun of(figures: List<Figure>): String {
        if (unitsOf(figures).size < 2) return totalOf(figures)

        return figures
            .groupBy { it.unit }
            .map { (unit, own) -> listOfNotNull(totalOf(own), unit).joinToString(" ") }
            .joinToString(EACH)
    }

    fun unitsOf(figures: List<Figure>): List<String> = figures.mapNotNull { it.unit }.distinct()

    /** Those of [figures] whose mark nothing tells, as they were read ("1,250 read as 1250"); null when none is so. */
    fun unclearOf(figures: List<Figure>): String? = figures
        .filter { it.isUnclear }
        .distinctBy { it.written }
        .takeIf { it.isNotEmpty() }
        ?.joinToString(SEPARATOR, postfix = UNCLEAR) {
            "${it.written} read as ${Arithmetic.written(abs(it.value))}"
        }

    private fun totalOf(figures: List<Figure>): String = Arithmetic.written(figures.sumOf { it.value })
}
