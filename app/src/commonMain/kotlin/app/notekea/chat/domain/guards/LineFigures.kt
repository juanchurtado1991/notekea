package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.turn.Found
import app.notekea.core.domain.figures.FigureValues
import app.notekea.core.domain.time.CalendarDate

/**
 * The sums and differences of two figures written on one line: 180 left of a row that says 300 planned and 120 spent
 * is what the line says, though no tool gave it.
 */
internal object LineFigures {
    /**
     * Every sum and difference of two figures of one line of [found], a note read; none of a sum the app did, whose
     * line "210 * 5 = 1050" would give 840, a wrong total.
     */
    fun workedOut(found: Found): List<Double> {
        if (!found.isOf(ReadTool.NAME)) return emptyList()

        return found
            .text
            .lines()
            .drop(n = 1)
            .flatMap { ofLine(it) }
    }

    private fun ofLine(line: String): List<Double> {
        val figures = FigureValues.allIn(line.replace(CalendarDate.ISO_DAY, " "))
        if (figures.size !in MOST) return emptyList()

        return figures.indices.flatMap { at ->
            figures
                .drop(n = at + 1)
                .flatMap { other ->
                    val one = figures[at]
                    listOf(one + other, one - other, other - one)
                }
        }
    }

    // A long line holds enough figures to back any other by chance.
    private val MOST = 2..4
}
