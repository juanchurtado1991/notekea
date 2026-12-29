package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.turn.Found
import app.notekea.core.domain.figures.FigureReader
import app.notekea.core.domain.figures.WorkedFigures
import kotlin.math.abs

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

        val reader = FigureReader(found.own)

        return found
            .own
            .lines()
            .drop(n = 1)
            .map { line -> reader.allIn(line).map { abs(it.value) } }
            .filter { it.size in MOST }
            .flatMap { WorkedFigures.ofPairs(it) }
    }

    // A long line holds enough figures to back any other by chance.
    private val MOST = 2..4
}
