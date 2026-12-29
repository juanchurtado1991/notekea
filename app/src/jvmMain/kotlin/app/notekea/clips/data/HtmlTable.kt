package app.notekea.clips.data

import app.notekea.core.domain.markdown.MarkdownSyntax
import org.jsoup.nodes.Element

/**
 * A page's table as a Markdown one: its first row the header, every row as wide as the widest, and a cell drawn over
 * several rows or columns written in each.
 */
internal object HtmlTable {
    fun of(table: Element): String {
        val rows = rowsOf(table).filter { row -> row.cells.values.any { it.text.isNotEmpty() } }

        // Where no cell starts there is no column, only a cell told to be wider than its table.
        val columns = rows.flatMap { it.starts }.distinct().sorted()
        val isTable = rows.size >= 2 && columns.size >= 2

        // A table of one column or one row lays a page out: its text is read as paragraphs.
        if (!isTable) {
            return rows
                .flatMap { row -> row.starts.map { row.textAt(it) } }
                .filter { it.isNotEmpty() }
                .joinToString("\n\n")
        }

        val lines = rows.map { row -> columns.joinToString(" | ", "| ", " |") { row.textAt(it) } }

        val rule = List(size = columns.size) { MarkdownSyntax.TABLE_DIVIDER_CELL }.joinToString(
            " | ",
            "| ",
            " |"
        )

        return (listOf(lines.first(), rule) + lines.drop(1)).joinToString("\n")
    }

    private fun rowsOf(table: Element): List<Row> {
        // The cells that reach down to the next row, by their column; none leaves its group (`thead`, `tbody`).
        val reaching = mutableMapOf<Element?, Map<Int, Cell>>()

        return table.select("tr").map { row ->
            val cells = reaching[row.parent()].orEmpty().toMutableMap()

            val starts = row.children().filter { it.normalName() == "th" || it.normalName() == "td" }.map { written ->
                val start = generateSequence(0) { it + 1 }.first { it !in cells }
                val cell = Cell(textOf(written), rowsBelow(written))
                repeat(spanOf(written, "colspan")) { cells[start + it] = cell }
                start
            }

            reaching[row.parent()] = cells
                .filterValues { it.rowsBelow > 0 }
                .mapValues { (_, cell) -> cell.copy(rowsBelow = cell.rowsBelow - 1) }

            Row(cells, starts)
        }
    }

    // In HTML a `rowspan` of 0 reaches the end of its group.
    private fun rowsBelow(cell: Element): Int =
        if (cell.attr(ROWS).toIntOrNull() == 0) Int.MAX_VALUE else spanOf(cell, ROWS) - 1

    private fun spanOf(cell: Element, side: String): Int = cell.attr(side).toIntOrNull()?.coerceIn(1, MOST_SPANNED) ?: 1

    private fun textOf(cell: Element): String = HtmlInline
        .of(node = cell)
        .replace("|", "\\|")

    /** A row's [cells] by their column, those of the rows above that reach it too, and where its own start. */
    private class Row(val cells: Map<Int, Cell>, val starts: List<Int>) {
        fun textAt(column: Int): String = cells[column]?.text.orEmpty()
    }

    private data class Cell(val text: String, val rowsBelow: Int)

    private const val ROWS = "rowspan"

    // As HTML limits a cell's columns.
    private const val MOST_SPANNED = 1000
}
