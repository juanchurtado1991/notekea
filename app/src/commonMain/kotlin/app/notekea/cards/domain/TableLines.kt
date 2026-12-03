package app.notekea.cards.domain

/**
 * A table's rows as the cards' maker reads them, each cell after its column's name: "Dish: Tacos | Cost: $31.20 |
 * Price: $85". A row alone does not say which of two amounts, two dates or two lists of names is which (the
 * developer's review of 2026-12-02: three cards of forty asked for a cell nobody could tell from the one beside it).
 */
internal class TableLines private constructor(
    /** The lines that are a table's header and its rule: no card comes from them. */
    val heads: Set<Int>,
    /** A table's rows by their line, each cell after its column's name. */
    val rows: Map<Int, String>
) {
    companion object {
        fun of(lines: List<String>): TableLines {
            val heads = mutableSetOf<Int>()
            val rows = mutableMapOf<Int, String>()
            var columns = emptyList<String>()

            lines.forEachIndexed { index, line ->
                val isRow = line.trimStart().startsWith(prefix = EDGE)
                val below = lines.getOrNull(index = index + 1).orEmpty()
                val isRuled = RULE.containsMatchIn(input = below)

                when {
                    !isRow -> {
                        columns = emptyList()
                    }

                    columns.isEmpty() && isRuled -> {
                        columns = cellsOf(line = line)
                        heads += index
                    }

                    RULE.containsMatchIn(input = line) -> {
                        heads += index
                    }

                    else -> {
                        val row = named(cells = cellsOf(line = line), columns = columns)
                        if (row != null) rows[index] = row
                    }
                }
            }

            return TableLines(heads = heads, rows = rows)
        }

        // Each of [cells] after its column's name; null for a row of a table with no header, or of other columns.
        private fun named(cells: List<String>, columns: List<String>): String? {
            val isOther = columns.isEmpty() || cells.size != columns.size
            if (isOther) return null

            return columns
                .zip(other = cells)
                .joinToString(separator = " | ") { (column, cell) ->
                    if (column.isEmpty()) cell else "$column: $cell"
                }
        }

        private fun cellsOf(line: String): List<String> = line
            .trim()
            .trim(EDGE_CHAR)
            .split(CELL_END)
            .map { it.trim() }

        private const val EDGE = "|"
        private const val EDGE_CHAR = '|'

        // A cell ends at a bar, but not at one a link's other name is written after: "[[Tacos\|tacos]]".
        private val CELL_END = Regex(pattern = "(?<!\\\\)\\|")
        private val RULE = Regex(pattern = "^\\s*\\|?\\s*:?-{3,}")
    }
}
