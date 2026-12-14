package app.notekea.chat.domain.loop.checks

import app.notekea.core.domain.figures.FigureValues
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * The sum of each column of figures of the last table the turn read as wide as a row added under it: held twice, the
 * 12B wrote the same wrong total row a third time and never called tally (held-out 2, batches 18u to 18z). The app
 * adds; the model writes what it is given, or leaves it.
 */
internal object TableSums {
    /**
     * "sums of the columns of the table read: Planned 7050; Spent 760" for [text]'s row added to [note], from the last
     * read of that note; a total row already under the table is not summed again. Null with no such table.
     */
    fun of(text: String, note: String, found: List<String>): String? {
        val row = text.lines().firstNotNullOfOrNull { cellsOf(line = it) } ?: return null
        val name = note.substringAfterLast(delimiter = '/').removeSuffix(suffix = ".md")
        val read = "read \"$name\""

        val table = found
            .asReversed()
            .filter { it.startsWith(prefix = read) }
            .firstNotNullOfOrNull { tableIn(text = it, width = row.size) }
            ?: return null

        val (header, all) = table

        val columns = header.indices.filter { column ->
            all.all { row ->
                valueOf(row = row, column = column) != null
            }
        }

        if (columns.isEmpty()) return null

        // A last row that is the sum of those above is the table's total, already there.
        val above = all.dropLast(n = 1)

        val isTotal = above.isNotEmpty() && columns.all { column ->
            val sum = sumOf(rows = above, column = column)

            val last = valueOf(
                row = all.last(),
                column = column
            ) ?: 0.0

            FigureValues.isSame(one = sum, other = last)
        }

        val rows = if (isTotal) above else all

        return columns.joinToString(prefix = PREFIX, separator = "; ") { column ->
            "${header[column]} ${writtenOf(sum = sumOf(rows = rows, column = column))}"
        }
    }

    private fun valueOf(row: List<String>, column: Int): Double? =
        FigureValues.valueOf(written = row[column])

    private fun sumOf(rows: List<List<String>>, column: Int): Double = rows.sumOf { row ->
        valueOf(row = row, column = column) ?: 0.0
    }

    // The last table of [text] with [width] cells a line: its header and its rows.
    private fun tableIn(text: String, width: Int): Pair<List<String>, List<List<String>>>? {
        val tables = mutableListOf<List<List<String>>>()
        var current = mutableListOf<List<String>>()

        text.lines().forEach { line ->
            val cells = cellsOf(line = line)

            if (cells == null) {
                if (current.isNotEmpty()) tables += current
                current = mutableListOf()
            } else if (!RULE.matches(input = line.trim())) {
                current += cells
            }
        }

        if (current.isNotEmpty()) tables += current

        val table = tables.lastOrNull { rows ->
            rows.size >= 2 && rows.all { it.size == width }
        } ?: return null

        return table.first() to table.drop(n = 1)
    }

    // The cells of a table line ("| a | b |"), or null for a line of no table.
    private fun cellsOf(line: String): List<String>? {
        val trimmed = line.trim()
        if (!trimmed.startsWith(prefix = "|")) return null

        return trimmed
            .trim('|')
            .split('|')
            .map { it.trim() }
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
    private val RULE = Regex(pattern = "^[\\s:|-]*-[\\s:|-]*$")
}
