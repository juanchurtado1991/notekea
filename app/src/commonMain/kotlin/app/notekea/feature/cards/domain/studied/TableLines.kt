package app.notekea.feature.cards.domain.studied

import app.notekea.core.common.markdown.TableRow

internal class TableLines private constructor(val heads: Set<Int>, val rows: Map<Int, String>) {
    companion object {
        fun of(lines: List<String>): TableLines {
            val heads = mutableSetOf<Int>()
            val rows = mutableMapOf<Int, String>()
            var columns = emptyList<String>()

            lines.forEachIndexed { index, line ->
                val cells = TableRow.cellsOf(line)
                val below = lines.getOrNull(index + 1).orEmpty()
                val isRuled = TableRow.isDelimiterRow(below)

                when {
                    cells == null -> {
                        columns = emptyList()
                    }

                    columns.isEmpty() && isRuled -> {
                        columns = cells
                        heads += index
                    }

                    TableRow.isDelimiterRow(line) -> {
                        heads += index
                    }

                    else -> {
                        val row = named(cells, columns)
                        if (row != null) rows[index] = row
                    }
                }
            }

            return TableLines(heads, rows)
        }

        private fun named(cells: List<String>, columns: List<String>): String? {
            val isOther = columns.isEmpty() || cells.size != columns.size
            if (isOther) return null

            return columns
                .zip(other = cells)
                .joinToString(" | ") { (column, cell) ->
                    if (column.isEmpty()) cell else "$column: $cell"
                }
        }
    }
}
