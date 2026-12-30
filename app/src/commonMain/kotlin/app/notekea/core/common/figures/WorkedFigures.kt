package app.notekea.core.common.figures

import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.TableRow

internal object WorkedFigures {
    private const val CENT = 0.005

    fun sumsIn(text: String, held: List<Double>): List<Double> = blocksOf(text = text).flatMap { rows ->
        val columns = rows.maxOf { it.size }

        (0 until columns).mapNotNull { column ->
            val cells = rows
                .mapNotNull { it.getOrNull(column) }
                .filter { isAmong(it, held) }

            cells.takeIf { it.size > 1 }?.sum()
        }
    }

    fun isWorked(value: Double, line: String, text: String, held: List<Double>): Boolean {
        val own = FigureValues
            .allIn(text = line)
            .filter { isAmong(it, held) }

        return isAmong(value, ofPairs(own) + sumsIn(text, held))
    }

    fun ofPairs(figures: List<Double>): List<Double> = figures.flatMapIndexed { at, one ->
        figures
            .drop(n = at + 1)
            .flatMap { other -> listOf(one + other, one - other, other - one) }
    }

    fun isAmong(value: Double, values: List<Double>): Boolean = values.any {
        kotlin.math.abs(it - value) < CENT
    }

    // The closing table pipe is optional, since people and models may leave it out.
    private fun blocksOf(text: String): List<List<List<Double?>>> {
        val blocks = mutableListOf<MutableList<List<Double?>>>(mutableListOf())

        text.lines().forEach { line ->
            val cells = TableRow.cellsOf(line, false)
            val isRule = TableRow.isDelimiterRow(line, false)
            val isItem = LineMarks.of(line).isListItem

            when {
                cells == null && !isItem -> blocks += mutableListOf<List<Double?>>()
                cells == null -> blocks.last() += FigureValues.allIn(line)
                !isRule -> blocks.last() += cells.map { FigureValues.firstIn(it) }
            }
        }

        return blocks.filter { it.size > 1 }
    }
}
