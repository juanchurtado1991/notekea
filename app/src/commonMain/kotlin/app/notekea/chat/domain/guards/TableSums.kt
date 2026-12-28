package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.app.FigureSum
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.turn.Found
import app.notekea.core.domain.figures.Figure
import app.notekea.core.domain.figures.FigureReader
import app.notekea.core.domain.figures.FigureValues
import app.notekea.core.domain.markdown.TableRow
import app.notekea.core.notes.domain.RelativePath

/**
 * The sum of each column of figures of the last table the turn read as wide as a row added under it: a model held
 * twice may write the same wrong total and never call tally. The app adds; the model writes what it is given.
 */
internal object TableSums {
    /**
     * "sums of the columns of the table read: Planned 7050; Spent 760" for [text]'s row added to [note], from the last
     * read of that note; a total row already under the table is not summed again. Null with no such table.
     */
    fun of(text: String, note: String, found: List<Found>): String? {
        val row = text.lines().firstNotNullOfOrNull { TableRow.cellsOf(it) } ?: return null
        val name = RelativePath(note).nameWithoutExtension

        val (header, all) = found
            .asReversed()
            .filter { it.isOf(ReadTool.NAME) && name in it.result.notes }
            .firstNotNullOfOrNull { tableIn(it.own, row.size) }
            ?: return null

        // The columns that are figures of one unit in every row, by their place.
        val columns = header
            .indices
            .associateWith { column -> all.mapNotNull { row -> row[column] } }
            .filterValues { it.size == all.size && FigureSum.unitsOf(it).size < 2 }

        if (columns.isEmpty()) return null

        // A last row that is the sum of those above is the table's total, already there.
        val isTotal = all.size > 1 && columns.values.all { figures ->
            FigureValues.isSame(figures.dropLast(1).sumOf { it.value }, figures.last().value)
        }

        val added = if (isTotal) columns.mapValues { (_, figures) -> figures.dropLast(1) } else columns
        val unclear = FigureSum.unclearOf(added.values.flatten())?.let { " ($it)" }.orEmpty()

        return added.entries.joinToString("; ", "$PREFIX$unclear: ") { (column, figures) ->
            "${header[column]} ${FigureSum.of(figures)}"
        }
    }

    // The last table of [text] with [width] cells a line: its header, and the figure each cell of its rows is, if one.
    private fun tableIn(text: String, width: Int): Pair<List<String>, List<List<Figure?>>>? {
        val tables = mutableListOf<List<List<String>>>()
        var current = mutableListOf<List<String>>()

        text.lines().forEach { line ->
            val cells = TableRow.cellsOf(line)

            if (cells == null) {
                if (current.isNotEmpty()) tables += current
                current = mutableListOf()
            } else if (!TableRow.isDelimiterRow(line)) {
                current += cells
            }
        }

        if (current.isNotEmpty()) tables += current

        val table = tables.lastOrNull { rows ->
            rows.size >= 2 && rows.all { it.size == width }
        } ?: return null

        val reader = FigureReader(text)
        return table.first() to table.drop(1).map { row -> row.map { reader.wholeOf(it) } }
    }

    private const val PREFIX = "sums of the columns of the table read"
}
