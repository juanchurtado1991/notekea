package app.notekea.core.domain.figures

import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.TableRow

/**
 * Figures a text may work out from those it writes: column sums of its tables or lists, and the sum or difference of
 * two on one line.
 */
internal object WorkedFigures {
    private const val CENT = 0.005

    /** What each column of [text]'s tables and lists adds up to, as far as its figures are among [held]. */
    fun sumsIn(
        text: String,
        held: List<Double>
    ): List<Double> = blocksOf(text = text).flatMap { rows ->
        val columns = rows.maxOf { it.size }

        (0 until columns).mapNotNull { column ->
            val cells = rows
                .mapNotNull { it.getOrNull(column) }
                .filter { isAmong(it, held) }

            cells.takeIf { it.size > 1 }?.sum()
        }
    }

    /** Whether [value] is a column sum of [text], or the sum or difference of two of the [held] of its line. */
    fun isWorked(value: Double, line: String, text: String, held: List<Double>): Boolean {
        val own = FigureValues
            .allIn(text = line)
            .filter { isAmong(it, held) }

        return isAmong(value, ofPairs(own) + sumsIn(text, held))
    }

    /** The sum and the differences of every two of [figures]. */
    fun ofPairs(figures: List<Double>): List<Double> = figures.flatMapIndexed { at, one ->
        figures
            .drop(n = at + 1)
            .flatMap { other -> listOf(one + other, one - other, other - one) }
    }

    fun isAmong(value: Double, values: List<Double>): Boolean = values.any {
        kotlin.math.abs(it - value) < CENT
    }

    // Its tables and lists, each row its figures in the order of its columns: a cell's first one, or a line's own.
    // A row is read by one rule, TableRow's with its closing pipe left optional (`| Rent | 870 | 12`), as a text
    // written by a person or a model may leave it out: its cells keep their columns.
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
