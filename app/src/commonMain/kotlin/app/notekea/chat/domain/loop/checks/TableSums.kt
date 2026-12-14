package app.notekea.chat.domain.loop.checks

import app.notekea.core.domain.figures.FigureValues

/**
 * The sum of each column of figures of the last table the turn read as wide as a row added under it: held twice, the
 * 12B wrote the same wrong total row a third time and never called tally (held-out 2, batches 18u to 18z). The app
 * adds; the model writes what it is given, or leaves it.
 */
internal object TableSums {
    /** "sums of the columns of the table read: Planned 7050; Spent 760" for [text]'s row, or null. */
    fun of(text: String, found: List<String>): String? {
        val row = text.lines().firstNotNullOfOrNull { cellsOf(line = it) } ?: return null

        val table = found.asReversed().firstNotNullOfOrNull { read ->
            tableIn(text = read, width = row.size)
        } ?: return null

        val (header, rows) = table

        val sums = header.indices.mapNotNull { column ->
            val values = rows.map { FigureValues.valueOf(written = it[column]) }
            val isFigures = values.isNotEmpty() && values.none { it == null }

            if (isFigures) {
                "${header[column]} ${writtenOf(sum = values.sumOf { it ?: 0.0 })}"
            } else {
                null
            }
        }

        if (sums.isEmpty()) return null
        return sums.joinToString(prefix = PREFIX, separator = "; ")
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

    private fun writtenOf(sum: Double): String {
        val whole = sum.toLong()
        return if (whole.toDouble() == sum) whole.toString() else sum.toString()
    }

    private const val PREFIX = "sums of the columns of the table read: "
    private val RULE = Regex(pattern = "^[\\s:|-]*-[\\s:|-]*$")
}
