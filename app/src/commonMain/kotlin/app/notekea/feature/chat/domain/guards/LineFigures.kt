package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.figures.FigureReader
import app.notekea.core.common.figures.WorkedFigures
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.turn.Found
import kotlin.math.abs

internal object LineFigures {
    /** Lines of the app's own sums are skipped: "210 * 5 = 1050" would back 840, a wrong total. */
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
