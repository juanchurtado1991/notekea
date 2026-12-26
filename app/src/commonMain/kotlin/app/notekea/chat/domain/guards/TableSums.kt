package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.turn.Found
import app.notekea.core.domain.figures.FigureValues
import app.notekea.core.domain.markdown.TableRow
import app.notekea.core.notes.domain.RelativePath
import kotlin.math.abs
import kotlin.math.roundToLong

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

        val table = found
            .asReversed()
            .filter { it.isOf(ReadTool.NAME) && name in it.result.notes }
            .firstNotNullOfOrNull { tableIn(it.text, row.size) }
            ?: return null

        val (header, all) = table

        val columns = header.indices.filter { column ->
            all.all { row ->
                valueOf(row = row, column = column) != null
            }
        }

        if (columns.isEmpty()) return null

        // A last row that is the sum of those above is the table's total, already there.
        val above = all.dropLast(1)

        val isTotal = above.isNotEmpty() && columns.all { column ->
            val sum = sumOf(above, column)

            val last = valueOf(
                all.last(),
                column
            ) ?: 0.0

            FigureValues.isSame(sum, last)
        }

        val rows = if (isTotal) above else all

        return columns.joinToString(prefix = PREFIX, separator = "; ") { column ->
            "${header[column]} ${writtenOf(sumOf(rows, column))}"
        }
    }

    private fun valueOf(row: List<String>, column: Int): Double? = FigureValues.valueOf(row[column])

    private fun sumOf(rows: List<List<String>>, column: Int): Double = rows.sumOf { row ->
        valueOf(row, column) ?: 0.0
    }

    // The last table of [text] with [width] cells a line: its header and its rows.
    private fun tableIn(text: String, width: Int): Pair<List<String>, List<List<String>>>? {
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

        return table.first() to table.drop(1)
    }

    // To the cent, as the cells are written: 0.1 + 0.2 is 0.3, never 0.30000000000000004.
    private fun writtenOf(sum: Double): String {
        val cents = (sum * CENTS).roundToLong()
        val whole = cents / CENTS.toLong()
        val part = abs(cents % CENTS.toLong())
        if (part == 0L) return whole.toString()

        val decimals = part
            .toString()
            .padStart(length = 2, padChar = '0')
            .trimEnd('0')

        return "$whole.$decimals"
    }

    private const val CENTS = 100.0
    private const val PREFIX = "sums of the columns of the table read: "
}
