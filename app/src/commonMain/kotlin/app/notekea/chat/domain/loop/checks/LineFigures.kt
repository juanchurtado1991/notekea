package app.notekea.chat.domain.loop.checks

import app.notekea.core.domain.figures.FigureValues

/**
 * The sums and differences of two figures written on one line: 180 left of a row that says 300 planned and 120 spent
 * is what the line says, yet no tool gave it, and the line asked for was never added (practice 21, 2026-12-15).
 */
internal object LineFigures {
    /** Every sum and difference of two figures of one line of [text]. */
    fun workedOut(text: String): List<Double> = text.lines().flatMap { line ->
        val figures = FigureValues.allIn(text = line.replace(regex = DAY, replacement = " "))
        if (figures.size !in MOST) return@flatMap emptyList()

        figures.indices.flatMap { at ->
            figures
                .drop(n = at + 1)
                .flatMap { other ->
                    val one = figures[at]
                    listOf(one + other, one - other, other - one)
                }
        }
    }

    // A day's year, month and day are no figures to add up.
    private val DAY = Regex(pattern = "\\d{4}-\\d{2}-\\d{2}")

    // A long line holds enough figures to back any other by chance.
    private val MOST = 2..4
}
